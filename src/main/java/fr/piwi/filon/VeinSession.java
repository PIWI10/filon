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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Un filon en cours : les blocs sont cassés un par un avec les mêmes paquets et le même temps de
 * cassage que si le joueur les minait à la main. Le serveur n'a donc besoin d'aucun mod.
 */
public final class VeinSession {
	/** Temps d'attente (en ticks) quand plus aucun bloc du filon n'est à portée. */
	private static final int IDLE_LIMIT = 60;

	private ClientLevel level;
	private BlockState originState;
	/** Les réglages au départ du filon : un changement en cours de route ne touche que le filon suivant. */
	private FilonConfig config;
	private Item tool;
	private final Set<BlockPos> remaining = new LinkedHashSet<>();
	private BlockPos current;
	private int ticksOnCurrent;
	private int maxTicksOnCurrent;
	private int idleTicks;
	private int broken;
	private int left;
	private boolean attackReleased;
	private boolean veinKeyReleased;

	public boolean isActive() {
		return level != null;
	}

	/** Les réglages avec lesquels le filon en cours a démarré. */
	FilonConfig config() {
		return config;
	}

	/** Blocs qui restent à miner, bloc en cours exclu. */
	Collection<BlockPos> plannedBlocks() {
		return remaining;
	}

	/** Le bloc en train d'être cassé, null entre deux blocs. */
	BlockPos currentBlock() {
		return current;
	}

	/** Blocs restants à miner (pour les tests). */
	public int remainingCount() {
		return remaining.size() + (current == null ? 0 : 1);
	}

	void start(ClientLevel level, LocalPlayer player, BlockPos origin, BlockState state) {
		FilonConfig config = FilonClient.config();
		BlockFilter filter = FilonClient.filter();
		if (!VeinFinder.canStart(player, state, config, filter)) {
			return;
		}
		List<BlockPos> vein = VeinFinder.find(level, origin, state, config, filter);
		if (vein.isEmpty()) {
			return;
		}
		this.level = level;
		this.originState = state;
		this.config = config;
		this.tool = player.getMainHandItem().getItem();
		remaining.clear();
		remaining.addAll(vein);
		current = null;
		idleTicks = 0;
		broken = 1;
		left = 0;
		attackReleased = false;
		veinKeyReleased = false;
		FilonClient.say(player, Component.translatable("filon.start", vein.size() + 1));
	}

	/** Appelé au début de Minecraft.continueAttack. Renvoie true pour remplacer le comportement vanilla. */
	public boolean onContinueAttack(Minecraft mc) {
		if (!isActive()) {
			return false;
		}
		LocalPlayer player = mc.player;
		MultiPlayerGameMode gameMode = mc.gameMode;
		if (player == null || gameMode == null || mc.level != level || !player.isAlive()) {
			reset();
			return false;
		}

		// Un nouveau clic gauche (après l'avoir relâché) rend la main au joueur.
		if (!mc.options.keyAttack.isDown()) {
			attackReleased = true;
		} else if (attackReleased) {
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
		if (held.getItem() != tool) {
			cancel(player, gameMode, Component.translatable("filon.cancel.tool"));
			return true;
		}
		if (held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() <= config.durabilityMargin) {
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
		step(player, gameMode);
		return true;
	}

	/** Filet de sécurité appelé à chaque fin de tick client. */
	void watchdog(Minecraft mc) {
		if (isActive() && (mc.player == null || mc.level != level)) {
			reset();
		}
	}

	private boolean inVein(BlockPos pos) {
		return VeinFinder.sameKind(originState, level.getBlockState(pos), config.oreVariants);
	}

	private void step(LocalPlayer player, MultiPlayerGameMode gameMode) {
		if (current != null) {
			if (!inVein(current)) {
				broken++;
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
			remaining.removeIf(pos -> !inVein(pos));
			BlockPos next = nearestReachable(player);
			if (next == null) {
				if (remaining.isEmpty() || ++idleTicks > IDLE_LIMIT) {
					finish(player, gameMode);
				}
				return;
			}
			idleTicks = 0;
			remaining.remove(next);
			float progress = level.getBlockState(next).getDestroyProgress(player, level, next);
			if (progress <= 0) {
				left++;
				return;
			}
			current = next;
			ticksOnCurrent = 0;
			maxTicksOnCurrent = 3 * Mth.ceil(1.0F / progress) + 40;
		}

		Direction face = Direction.getApproximateNearest(player.getEyePosition().subtract(Vec3.atCenterOf(current)));
		if (gameMode.continueDestroyBlock(current, face)) {
			Compat.afterMiningTick(level, player, current, face);
		} else {
			left++;
			current = null;
		}
	}

	private BlockPos nearestReachable(LocalPlayer player) {
		Vec3 eye = player.getEyePosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : remaining) {
			if (!player.isWithinBlockInteractionRange(pos, 0.0)) {
				continue;
			}
			if (config.protectFloor && supportsPlayer(player, pos)) {
				continue;
			}
			double distance = Vec3.atCenterOf(pos).distanceToSqr(eye);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = pos;
			}
		}
		return best;
	}

	private static boolean supportsPlayer(LocalPlayer player, BlockPos pos) {
		return pos.getY() < player.getY() && new AABB(pos).intersects(player.getBoundingBox().move(0, -0.5, 0));
	}

	private void pauseCurrent(MultiPlayerGameMode gameMode) {
		if (current != null) {
			gameMode.stopDestroyBlock();
			remaining.add(current);
			current = null;
		}
	}

	private void finish(LocalPlayer player, MultiPlayerGameMode gameMode) {
		if (gameMode.isDestroying()) {
			gameMode.stopDestroyBlock();
		}
		left += remaining.size();
		FilonClient.say(player, left == 0
				? Component.translatable("filon.done", broken)
				: Component.translatable("filon.done.partial", broken, left));
		reset();
	}

	private void cancel(LocalPlayer player, MultiPlayerGameMode gameMode, Component message) {
		gameMode.stopDestroyBlock();
		FilonClient.say(player, message);
		reset();
	}

	private void reset() {
		level = null;
		originState = null;
		config = null;
		tool = null;
		current = null;
		remaining.clear();
	}
}
