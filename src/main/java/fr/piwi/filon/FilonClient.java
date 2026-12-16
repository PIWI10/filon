package fr.piwi.filon;

import com.mojang.blaze3d.platform.InputConstants;
import fr.piwi.filon.compat.Compat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class FilonClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("filon");

	/** Période (en ticks) de la surveillance de config/filon.json. */
	private static final int WATCH_PERIOD = 20;
	/** Ticks pendant lesquels l'aperçu se tait après un message de Filon, le temps de le lire. */
	private static final int MESSAGE_HOLD = 50;

	private static final VeinSession SESSION = new VeinSession();
	private static ConfigStore store = new ConfigStore(Path.of("config", "filon.json"));
	private static BlockFilter filter;
	private static FilonConfig filterConfig;
	private static KeyMapping veinKey;

	/** Mode bascule : le minage en filon est-il activé ? */
	private static boolean toggled;
	private static boolean keyWasDown;
	private static int tick;

	// Aperçu de la taille du filon visé.
	private static int previewQuiet;
	private static BlockPos previewPos;
	private static BlockState previewState;
	private static FilonConfig previewConfig;
	private static int previewCount;
	private static List<BlockPos> previewBlocks = List.of();
	private static boolean previewShown;
	private static final VeinHighlight HIGHLIGHT = new VeinHighlight();

	public static VeinSession session() {
		return SESSION;
	}

	public static ConfigStore store() {
		return store;
	}

	public static FilonConfig config() {
		return store.get();
	}

	/** La liste de blocs des réglages en service (reconstruite quand les réglages changent). */
	public static BlockFilter filter() {
		FilonConfig config = store.get();
		if (filter == null || filterConfig != config) {
			filter = new BlockFilter(config);
			filterConfig = config;
		}
		return filter;
	}

	public static KeyMapping veinKey() {
		return veinKey;
	}

	/** Le prochain bloc cassé lance-t-il un filon ? Touche tenue (mode maintenu) ou bascule activée. */
	public static boolean armed() {
		return config().mode == FilonConfig.Mode.TOGGLE ? toggled : veinKey.isDown();
	}

	/** Taille du filon que l'aperçu vient de compter, 0 s'il n'y en a pas (pour les tests). */
	public static int previewCount() {
		return previewCount;
	}

	/** Message au-dessus de la barre d'action. */
	static void say(LocalPlayer player, Component message) {
		player.sendOverlayMessage(message);
		previewQuiet = MESSAGE_HOLD;
		previewShown = false;
	}

	/** Annonce au joueur le résultat d'une relecture de config/filon.json. */
	static void report(ConfigStore.Poll poll, LocalPlayer player) {
		if (poll == ConfigStore.Poll.RELOADED) {
			LOGGER.info("config/filon.json rechargé (max {} blocs, mode {})", config().maxBlocks, config().mode);
			if (player != null) {
				player.sendSystemMessage(Component.translatable("filon.config.reloaded"));
			}
		} else if (poll == ConfigStore.Poll.INVALID) {
			LOGGER.warn("config/filon.json illisible, réglages précédents gardés : {}", store.lastError());
			if (player != null) {
				player.sendSystemMessage(Component.translatable("filon.config.invalid", String.valueOf(store.lastError())));
			}
		}
	}

	@Override
	public void onInitializeClient() {
		store = new ConfigStore(FabricLoader.getInstance().getConfigDir().resolve("filon.json"));
		if (store.load() == ConfigStore.Poll.INVALID) {
			LOGGER.warn("config/filon.json illisible, valeurs par défaut utilisées : {}", store.lastError());
		}

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("filon", "main"));
		// Même touche par défaut que FTB Ultimine : ` en QWERTY, ² en AZERTY.
		veinKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.filon.vein", InputConstants.KEY_GRAVE, category));

		ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> {
			if (!SESSION.isActive() && armed()) {
				SESSION.start(level, player, pos, state);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(FilonClient::onEndTick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> FilonCommands.register(dispatcher));

		LOGGER.info("Filon prêt (max {} blocs, mode {})", config().maxBlocks, config().mode);
	}

	private static void onEndTick(Minecraft mc) {
		SESSION.watchdog(mc);
		tick++;
		LocalPlayer player = mc.player;
		if (tick % WATCH_PERIOD == 0) {
			report(store.poll(), player);
		}

		FilonConfig config = config();
		// Un nouvel appui = un clic compté par le jeu alors que la touche n'était pas tenue au tick
		// précédent. On voit ainsi un appui bref (relâché avant la fin du tick) sans compter les
		// répétitions du clavier quand la touche reste enfoncée.
		boolean clicked = false;
		while (veinKey.consumeClick()) {
			clicked = true;
		}
		boolean pressed = clicked && !keyWasDown;
		keyWasDown = veinKey.isDown();
		if (player == null || config.mode != FilonConfig.Mode.TOGGLE) {
			toggled = false;
		} else if (pressed) {
			toggled = !toggled;
			say(player, Component.translatable(toggled ? "filon.toggle.on" : "filon.toggle.off"));
		}

		preview(mc, player, config);
		highlight(config);
	}

	/** Contour du filon visé, ou des blocs qui restent pendant le minage. */
	private static void highlight(FilonConfig config) {
		if (SESSION.isActive()) {
			FilonConfig used = SESSION.config();
			if (used.highlight) {
				HIGHLIGHT.draw(SESSION.plannedBlocks(), SESSION.currentBlock(), used.rgb());
			}
		} else if (config.highlight && previewCount > 1) {
			HIGHLIGHT.draw(previewBlocks, null, config.rgb());
		} else {
			HIGHLIGHT.clear();
		}
	}

	/** Positions du filon visé que le contour montre (pour les tests). */
	public static List<BlockPos> previewBlocks() {
		return previewBlocks;
	}

	/** Pendant que la touche est armée, affiche combien de blocs compte le filon visé. */
	private static void preview(Minecraft mc, LocalPlayer player, FilonConfig config) {
		boolean quiet = previewQuiet > 0;
		if (quiet) {
			previewQuiet--;
		}
		BlockPos pos = null;
		if ((config.preview || config.highlight) && player != null && mc.level != null && !SESSION.isActive() && armed() && !Compat.screenOpen(mc)) {
			pos = Compat.targetedBlock(mc);
		}
		if (pos == null) {
			previewPos = null;
			previewState = null;
			previewCount = 0;
			previewBlocks = List.of();
			if (!quiet) {
				hidePreview(player);
			}
			return;
		}
		BlockState state = mc.level.getBlockState(pos);
		boolean moved = !pos.equals(previewPos) || state != previewState || config != previewConfig;
		if (!moved && tick % 10 != 0) {
			return;
		}
		List<BlockPos> blocks = new ArrayList<>();
		if (VeinFinder.canStart(player, state, config, filter())) {
			blocks.add(pos.immutable());
			blocks.addAll(VeinFinder.find(mc.level, pos, state, config, filter()));
		}
		int count = blocks.size();
		boolean changed = moved || count != previewCount;
		previewPos = pos.immutable();
		previewState = state;
		previewConfig = config;
		previewCount = count;
		previewBlocks = List.copyOf(blocks);
		if (quiet) {
			return;
		}
		if (count <= 1 || !config.preview) {
			hidePreview(player);
		} else if (changed || tick % 20 == 0) {
			// Le message s'efface tout seul au bout de 3 s : on le repose tant que le filon est visé.
			player.sendOverlayMessage(Component.translatable("filon.preview", count));
			previewShown = true;
		}
	}

	private static void hidePreview(LocalPlayer player) {
		if (previewShown && player != null) {
			player.sendOverlayMessage(Component.empty());
		}
		previewShown = false;
	}
}
