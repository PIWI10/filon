package fr.piwi.filon;

import fr.piwi.filon.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Un filon en cours (ou un tunnel, un escalier, une récolte…) : les blocs sont cassés un par un avec les
 * mêmes paquets et le même temps de cassage que si le joueur les minait à la main. Le serveur n'a donc
 * besoin d'aucun mod.
 *
 * <p>Chaque position prévue garde le bloc qu'on s'attend à y trouver : un bloc a été cassé quand ce
 * n'est plus lui. Un tunnel à travers des blocs différents se suit donc comme un filon d'un seul bloc.
 */
public final class VeinSession {
	/** Temps d'attente (en ticks) quand plus aucun bloc du filon n'est à portée. */
	private static final int IDLE_LIMIT = 60;
	/** Temps laissé au gravier pour retomber dans un tunnel avant de déclarer la forme finie. */
	private static final int FALL_WAIT = 30;
	/** Une plante récoltée tous les deux ticks : dix par seconde, le rythme d'un joueur qui balaie le champ. */
	private static final int HARVEST_PERIOD = 2;

	private ClientLevel level;
	/** Les réglages au départ du filon : un changement en cours de route ne touche que le filon suivant. */
	private FilonConfig config;
	private MiningShape shape;
	private boolean harvest;
	private Item tool;
	/** Les blocs qui restent, chacun avec le bloc qu'on s'attend à y trouver. */
	private final MiningQueue remaining = new MiningQueue();
	/** Positions déjà creusées par une forme géométrique : du gravier qui y retombe repart dans la file. */
	private final Set<BlockPos> mined = new HashSet<>();
	private int refills;
	/** Ticks sans rien à faire, file vide : on laisse le temps au gravier de tomber avant de finir. */
	private int quietTicks;
	private long startedAt;
	private BlockPos current;
	private Block currentBlock;
	private int ticksOnCurrent;
	private int maxTicksOnCurrent;
	private int idleTicks;
	private int broken;
	private int left;
	private boolean attackReleased;
	private boolean veinKeyReleased;
	// Récolte : plantes à replanter, et la case de la barre d'outils à remettre à la fin.
	private final ArrayDeque<Replant> replants = new ArrayDeque<>();
	private int restoreSlot = -1;
	private int cooldown;
	private int replanted;
	private int queued;

	private record Replant(BlockPos pos, Item seed) {
	}

	public boolean isActive() {
		return level != null;
	}

	/** Les réglages avec lesquels le filon en cours a démarré. */
	FilonConfig config() {
		return config;
	}

	/** Blocs qui restent à miner, bloc en cours exclu. */
	Collection<BlockPos> plannedBlocks() {
		return remaining.positions();
	}

	/**
	 * Le bloc de la file le plus proche quand plus rien n'est à portée (le contour montre une flèche vers
	 * lui), null sinon.
	 */
	public BlockPos waitingFor(LocalPlayer player) {
		if (!isActive() || harvest || current != null || idleTicks == 0 || remaining.isEmpty()) {
			return null;
		}
		return remaining.nearestAnywhere(player.getEyePosition());
	}

	/** Le bloc en train d'être cassé, null entre deux blocs. */
	BlockPos currentBlock() {
		return current;
	}

	/** Blocs restants à miner (pour les tests). */
	public int remainingCount() {
		return remaining.size() + (current == null ? 0 : 1);
	}

	/** Plantes replantées par la récolte en cours ou la dernière (pour les tests). */
	public int replanted() {
		return replanted;
	}

	/** Le joueur vient de casser {@code origin} par sa face {@code face} : on lance la forme des réglages. */
	void start(ClientLevel level, LocalPlayer player, BlockPos origin, BlockState state, Direction face) {
		FilonConfig config = FilonClient.config();
		BlockFilter filter = FilonClient.filter();
		if (!VeinFinder.canStart(player, state, config, filter)) {
			return;
		}
		List<BlockPos> plan = VeinFinder.plan(level, player, origin, state, face, config, filter);
		if (plan.isEmpty()) {
			return;
		}
		begin(level, player, config, plan, false);
		broken = 1;
		FilonStats.broke(state.getBlock());
		FilonClient.say(player, Component.translatable("filon.start", shape.displayName(config.size), plan.size() + 1));
	}

	/** Clic droit sur une plante mûre, touche armée : on récolte le champ et on replante. */
	void startHarvest(ClientLevel level, LocalPlayer player, BlockPos origin, BlockState state) {
		FilonConfig config = FilonClient.config();
		List<BlockPos> field = VeinFinder.planHarvest(level, origin, state, config);
		begin(level, player, config, field, true);
		broken = 0;
		FilonClient.say(player, Component.translatable("filon.harvest.start", field.size()));
	}

	private void begin(ClientLevel level, LocalPlayer player, FilonConfig config, List<BlockPos> plan, boolean harvest) {
		this.level = level;
		this.config = config;
		this.shape = config.shape;
		this.harvest = harvest;
		this.tool = player.getMainHandItem().getItem();
		remaining.clear();
		for (BlockPos pos : plan) {
			remaining.add(pos, level.getBlockState(pos).getBlock());
		}
		mined.clear();
		refills = 0;
		quietTicks = 0;
		startedAt = System.currentTimeMillis();
		current = null;
		currentBlock = null;
		idleTicks = 0;
		left = 0;
		cooldown = 0;
		replanted = 0;
		queued = 0;
		replants.clear();
		restoreSlot = -1;
		attackReleased = false;
		veinKeyReleased = false;
	}

	/** Appelé au début de Minecraft.continueAttack. Renvoie true pour remplacer le comportement vanilla. */
	public boolean onContinueAttack(Minecraft mc) {
		if (!isActive()) {
			return false;
		}
		LocalPlayer player = mc.player;
		MultiPlayerGameMode gameMode = mc.gameMode;
		if (player == null || gameMode == null || mc.level != level || !player.isAlive()) {
			reset(player);
			return false;
		}

		// Un nouveau clic gauche (après l'avoir relâché) : avec la file d'attente, il ajoute le bloc visé
		// (voir onStartAttack) ; sans elle, ou pendant une récolte, il rend la main au joueur.
		boolean queueing = !harvest && config.queueOnClick;
		if (!mc.options.keyAttack.isDown()) {
			attackReleased = true;
		} else if (attackReleased && !queueing) {
			cancel(player, gameMode, Component.translatable("filon.cancel", broken));
			return false;
		}
		// La touche Filon arrête le filon en cours : la bascule coupée en mode bascule,
		// un nouvel appui (après l'avoir relâchée) en mode maintenu.
		if (config.mode == FilonConfig.Mode.TOGGLE) {
			if (!FilonClient.armed()) {
				cancel(player, gameMode, Component.translatable("filon.cancel", broken));
				return true;
			}
		} else if (!FilonClient.veinKey().isDown()) {
			veinKeyReleased = true;
		} else if (veinKeyReleased) {
			cancel(player, gameMode, Component.translatable("filon.cancel", broken));
			return true;
		}

		ItemStack held = player.getMainHandItem();
		if (!harvest && held.getItem() != tool) {
			cancel(player, gameMode, Component.translatable("filon.cancel.tool"));
			return true;
		}
		if (!harvest && held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() <= config.durabilityMargin) {
			cancel(player, gameMode, Component.translatable("filon.cancel.durability"));
			return true;
		}
		if (config.minFood > 0 && player.getFoodData().getFoodLevel() <= config.minFood) {
			cancel(player, gameMode, Component.translatable("filon.cancel.food"));
			return true;
		}
		// Menu ouvert ou en train de manger : pause.
		if (Compat.screenOpen(mc) || player.isUsingItem()) {
			pauseCurrent(gameMode);
			return true;
		}
		if (harvest) {
			harvestStep(player, gameMode);
		} else {
			step(player, gameMode);
		}
		return true;
	}

	/**
	 * Appelé au début de Minecraft.startAttack, à chaque nouveau clic gauche. Pendant un filon, le clic
	 * sur un bloc l'ajoute à la file (avec sa forme : son filon, son tunnel…) au lieu de commencer à le
	 * casser : le serveur ne casse qu'un bloc à la fois par joueur, donc Filon et le joueur ne peuvent
	 * pas miner en même temps ; le joueur désigne, Filon enchaîne. Renvoie true pour annuler le clic vanilla.
	 */
	public boolean onStartAttack(Minecraft mc) {
		if (!isActive() || mc.player == null || mc.gameMode == null || mc.level != level) {
			return false;
		}
		if (harvest || !config.queueOnClick) {
			// Sans file (ou pendant une récolte), le clic rend la main au joueur, même s'il est trop
			// bref pour qu'on voie le bouton enfoncé au tick suivant.
			cancel(mc.player, mc.gameMode, Component.translatable("filon.cancel", broken));
			return false;
		}
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			// Un mob, ou le vide : le clic suit son cours normal (on peut se défendre pendant un filon).
			return false;
		}
		queue(mc.player, hit.getBlockPos(), hit.getDirection());
		return true;
	}

	/** Ajoute à la file le bloc cliqué et ce que la forme des réglages en cours y ajoute. */
	private void queue(LocalPlayer player, BlockPos origin, Direction face) {
		FilonConfig now = FilonClient.config();
		BlockFilter filter = FilonClient.filter();
		if (!VeinFinder.mineable(level, player, origin, now, filter)) {
			FilonClient.say(player, Component.translatable("filon.queue.refused"));
			return;
		}
		BlockState state = level.getBlockState(origin);
		List<BlockPos> plan = new ArrayList<>();
		plan.add(origin.immutable());
		plan.addAll(VeinFinder.plan(level, player, origin, state, face, now, filter));
		int added = 0;
		for (BlockPos pos : plan) {
			if (!pos.equals(current) && remaining.add(pos, level.getBlockState(pos).getBlock())) {
				added++;
			}
		}
		idleTicks = 0;
		queued += added;
		FilonClient.say(player, Component.translatable("filon.queue.added", added, remainingCount()));
	}

	/** Appelé au début de Minecraft.startUseItem (clic droit). Renvoie true si le clic a retiré un bloc de la file. */
	public boolean onStartUseItem(Minecraft mc) {
		return mc.player != null && mc.level == level && mc.hitResult instanceof BlockHitResult hit
				&& hit.getType() == HitResult.Type.BLOCK && unqueue(mc.player, hit.getBlockPos());
	}

	/**
	 * Clic droit sur un bloc de la file pendant un filon : il en sort ; accroupi, tout son groupe (les
	 * blocs identiques de la file qui le touchent) en sort. Renvoie true si le clic a servi à ça.
	 */
	boolean unqueue(LocalPlayer player, BlockPos pos) {
		if (!isActive() || harvest || !remaining.contains(pos)) {
			return false;
		}
		int removed = remaining.removeGroup(pos, player.isShiftKeyDown());
		queued -= Math.min(queued, removed);
		FilonClient.say(player, Component.translatable("filon.queue.removed", removed, remainingCount()));
		return true;
	}

	/** Blocs ajoutés à la file par des clics pendant le filon en cours ou le dernier (pour les tests). */
	public int queued() {
		return queued;
	}

	/** Filet de sécurité appelé à chaque fin de tick client. */
	void watchdog(Minecraft mc) {
		if (isActive() && (mc.player == null || mc.level != level)) {
			reset(mc.player);
		}
	}

	/** Le bloc prévu est-il encore là ? */
	private boolean stillThere(BlockPos pos, Block expected) {
		return level.getBlockState(pos).getBlock() == expected;
	}

	private void step(LocalPlayer player, MultiPlayerGameMode gameMode) {
		if (current != null) {
			if (!stillThere(current, currentBlock)) {
				broken++;
				FilonStats.broke(currentBlock);
				if (shape.geometric()) {
					mined.add(current);
				}
				quietTicks = 0;
				current = null;
			} else if (!player.isWithinBlockInteractionRange(current, 0.5)) {
				pauseCurrent(gameMode);
			} else if (++ticksOnCurrent > maxTicksOnCurrent) {
				gameMode.stopDestroyBlock();
				left++;
				current = null;
			}
		}

		if (current == null) {
			remaining.dropGone(this::stillThere);
			refill(player);
			BlockPos next = remaining.nearest(player.getEyePosition(), pos -> player.isWithinBlockInteractionRange(pos, 0.0), pos -> skip(player, pos));
			if (next == null) {
				// File vide : on attend un instant le gravier qui tomberait dans le tunnel, puis c'est fini.
				// Encore des blocs, mais hors de portée : 3 s pour s'approcher (une flèche montre où).
				boolean waitForFalling = shape.geometric() && ++quietTicks < FALL_WAIT;
				if ((remaining.isEmpty() && !waitForFalling) || (!remaining.isEmpty() && ++idleTicks > IDLE_LIMIT)) {
					finish(player, gameMode);
				}
				return;
			}
			if (inventoryFull(player)) {
				cancel(player, gameMode, Component.translatable("filon.cancel.full", broken));
				return;
			}
			idleTicks = 0;
			Block expected = remaining.remove(next);
			BlockState state = level.getBlockState(next);
			chooseTool(player, state);
			float progress = state.getDestroyProgress(player, level, next);
			if (progress <= 0) {
				left++;
				return;
			}
			current = next;
			currentBlock = expected;
			ticksOnCurrent = 0;
			maxTicksOnCurrent = 3 * Mth.ceil(1.0F / progress) + 40;
		}

		Direction face = faceTowards(player, current);
		if (gameMode.continueDestroyBlock(current, face)) {
			Compat.afterMiningTick(level, player, current, face);
		} else {
			left++;
			current = null;
		}
	}

	/** Un bloc de la file qu'on laisse en place pour l'instant (pas une fin de filon). */
	private boolean skip(LocalPlayer player, BlockPos pos) {
		if (config.protectFloor && supportsPlayer(player, pos)) {
			return true;
		}
		// Ne jamais ouvrir un passage à la lave ou à l'eau (elle a pu couler depuis le plan).
		return config.protectFluids && VeinFinder.holdsFluid(level, pos);
	}

	/** Du gravier, du sable… retombé dans un trou déjà creusé par la forme repart dans la file. */
	private void refill(LocalPlayer player) {
		if (mined.isEmpty() || refills >= config.maxBlocks) {
			return;
		}
		BlockFilter filter = FilonClient.filter();
		for (BlockPos pos : mined) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof FallingBlock && !remaining.contains(pos) && VeinFinder.mineable(level, player, pos, config, filter)) {
				remaining.put(pos, state.getBlock());
				refills++;
				quietTicks = 0;
			}
		}
	}

	/** Plus aucune case libre : ce qui tomberait du prochain bloc resterait par terre. */
	private boolean inventoryFull(LocalPlayer player) {
		return config.stopWhenFull && player.getInventory().getFreeSlot() < 0;
	}

	/**
	 * Choix automatique de l'outil (réglage autoTool, désactivé par défaut) : la case de la barre qui
	 * fait tomber le bloc et le casse le plus vite. La case d'origine revient à la fin du filon.
	 */
	private void chooseTool(LocalPlayer player, BlockState state) {
		if (!config.autoTool) {
			return;
		}
		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		int best = selected;
		float bestSpeed = usable(inventory.getItem(selected), state) ? inventory.getItem(selected).getDestroySpeed(state) : -1;
		for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (usable(stack, state) && stack.getDestroySpeed(state) > bestSpeed) {
				best = slot;
				bestSpeed = stack.getDestroySpeed(state);
			}
		}
		if (best != selected) {
			if (restoreSlot < 0) {
				restoreSlot = selected;
			}
			inventory.setSelectedSlot(best);
			tool = inventory.getItem(best).getItem();
		}
	}

	/** Cet objet fait tomber le bloc et n'est pas au bord de la casse. */
	private boolean usable(ItemStack stack, BlockState state) {
		if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= config.durabilityMargin) {
			return false;
		}
		return !state.requiresCorrectToolForDrops() || stack.isCorrectToolForDrops(state);
	}

	// ------------------------------------------------------------------ récolte

	/**
	 * Une action par période : replanter une plante déjà cueillie, sinon cueillir la plus proche (elle
	 * part d'un coup, comme au clic). Le semis est le clic droit d'un joueur sur la terre labourée.
	 */
	private void harvestStep(LocalPlayer player, MultiPlayerGameMode gameMode) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		// D'abord une plante cueillie qu'on peut replanter maintenant ; les autres attendent leur tour
		// (terre pas encore à portée, graines pas encore ramassées).
		for (int i = replants.size(); i > 0; i--) {
			Replant pending = replants.poll();
			Sowing sowing = replant(player, gameMode, pending);
			if (sowing == Sowing.DONE) {
				cooldown = HARVEST_PERIOD - 1;
				return;
			}
			if (sowing == Sowing.LATER) {
				replants.add(pending);
			}
		}
		remaining.dropGone((pos, crop) -> stillThere(pos, crop) && VeinFinder.matureCrop(level.getBlockState(pos)));
		BlockPos next = remaining.nearest(player.getEyePosition(),
				pos -> player.isWithinBlockInteractionRange(pos, 0.0) && (!config.replant || player.isWithinBlockInteractionRange(pos.below(), 0.0)),
				pos -> false);
		if (next == null) {
			if ((remaining.isEmpty() && replants.isEmpty()) || ++idleTicks > IDLE_LIMIT) {
				finish(player, gameMode);
			}
			return;
		}
		if (inventoryFull(player)) {
			cancel(player, gameMode, Component.translatable("filon.cancel.full", broken));
			return;
		}
		idleTicks = 0;
		Block crop = remaining.remove(next);
		Direction face = faceTowards(player, next);
		gameMode.startDestroyBlock(next, face);
		Compat.afterMiningTick(level, player, next, face);
		if (!stillThere(next, crop)) {
			broken++;
			FilonStats.broke(crop);
			if (config.replant) {
				replants.add(new Replant(next, crop.asItem()));
			}
		}
		cooldown = HARVEST_PERIOD - 1;
	}

	/** Ce qu'a donné une tentative de semis. */
	private enum Sowing {
		/** Le clic a été fait. */
		DONE,
		/** Pas maintenant : terre hors de portée, ou pas encore de graine dans les mains ni la barre. */
		LATER,
		/** Plus rien à faire : la place est déjà prise (replantée par quelqu'un d'autre…). */
		GONE
	}

	/** Replante une graine sur la terre sous {@code replant.pos}. */
	private Sowing replant(LocalPlayer player, MultiPlayerGameMode gameMode, Replant replant) {
		BlockPos soil = replant.pos().below();
		if (!level.getBlockState(replant.pos()).isAir()) {
			return Sowing.GONE;
		}
		if (!player.isWithinBlockInteractionRange(soil, 0.0)) {
			return Sowing.LATER;
		}
		InteractionHand hand = handWith(player, replant.seed());
		if (hand == null) {
			return Sowing.LATER;
		}
		BlockHitResult target = new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false);
		ItemStack used = player.getItemInHand(hand).copy();
		InteractionResult result = gameMode.useItemOn(player, hand, target);
		Compat.afterUseItemOn(player, hand, used, result);
		if (result.consumesAction()) {
			replanted++;
		}
		return Sowing.DONE;
	}

	/**
	 * La main qui tient la graine : la main secondaire, la main principale, ou une case de la barre
	 * d'outils qu'on sélectionne (l'ancienne case revient à la fin de la récolte).
	 */
	private InteractionHand handWith(LocalPlayer player, Item seed) {
		if (player.getOffhandItem().is(seed)) {
			return InteractionHand.OFF_HAND;
		}
		if (player.getMainHandItem().is(seed)) {
			return InteractionHand.MAIN_HAND;
		}
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
			if (inventory.getItem(slot).is(seed)) {
				if (restoreSlot < 0) {
					restoreSlot = inventory.getSelectedSlot();
				}
				inventory.setSelectedSlot(slot);
				return InteractionHand.MAIN_HAND;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ commun

	private static Direction faceTowards(LocalPlayer player, BlockPos pos) {
		return Direction.getApproximateNearest(player.getEyePosition().subtract(Vec3.atCenterOf(pos)));
	}

	private static boolean supportsPlayer(LocalPlayer player, BlockPos pos) {
		return pos.getY() < player.getY() && new AABB(pos).intersects(player.getBoundingBox().move(0, -0.5, 0));
	}

	private void pauseCurrent(MultiPlayerGameMode gameMode) {
		if (current != null) {
			gameMode.stopDestroyBlock();
			remaining.put(current, currentBlock);
			current = null;
		}
	}

	private void finish(LocalPlayer player, MultiPlayerGameMode gameMode) {
		if (gameMode.isDestroying()) {
			gameMode.stopDestroyBlock();
		}
		left += remaining.size();
		long seconds = Math.max(1, (System.currentTimeMillis() - startedAt + 500) / 1000);
		Component message;
		if (harvest) {
			message = Component.translatable("filon.harvest.done", broken, replanted);
		} else if (left == 0) {
			message = Component.translatable("filon.done", broken, seconds);
		} else {
			message = Component.translatable("filon.done.partial", broken, left, seconds);
		}
		FilonClient.say(player, message);
		FilonStats.session(harvest ? "harvest" : shape.id(), broken, left, replanted, seconds, "done");
		reset(player);
	}

	private void cancel(LocalPlayer player, MultiPlayerGameMode gameMode, Component message) {
		gameMode.stopDestroyBlock();
		FilonClient.say(player, message);
		long seconds = Math.max(1, (System.currentTimeMillis() - startedAt + 500) / 1000);
		FilonStats.session(harvest ? "harvest" : shape.id(), broken, remaining.size(), replanted, seconds, "stopped");
		reset(player);
	}

	private void reset(LocalPlayer player) {
		if (restoreSlot >= 0 && player != null) {
			player.getInventory().setSelectedSlot(restoreSlot);
		}
		restoreSlot = -1;
		level = null;
		config = null;
		shape = null;
		tool = null;
		current = null;
		currentBlock = null;
		remaining.clear();
		mined.clear();
		replants.clear();
	}
}
