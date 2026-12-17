package fr.piwi.filon;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.piwi.filon.compat.Compat;
import fr.piwi.filon.screen.SettingsScreens;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * La commande {@code /filon} : tous les réglages se changent en jeu, sans rouvrir le fichier.
 * C'est une commande client : rien n'est envoyé au serveur.
 */
final class FilonCommands {
	private static final SuggestionProvider<FabricClientCommandSource> BLOCKS = (context, builder) -> {
		List<String> ids = new ArrayList<>();
		for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
			ids.add(id.toString());
		}
		return suggest(ids, builder);
	};
	private static final SuggestionProvider<FabricClientCommandSource> LISTED =
			(context, builder) -> suggest(FilonClient.config().blocks, builder);

	private FilonCommands() {
	}

	static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("filon")
				.executes(context -> status(context.getSource()));
		root.then(ClientCommands.literal("status").executes(context -> status(context.getSource())));
		root.then(ClientCommands.literal("help").executes(context -> help(context.getSource())));
		root.then(ClientCommands.literal("config").executes(context -> openScreen(context.getSource())));

		root.then(number("max", 1, FilonConfig.MAX_BLOCKS_LIMIT, (config, value) -> config.maxBlocks = value));
		root.then(number("margin", 0, 10_000, (config, value) -> config.durabilityMargin = value));
		root.then(number("food", 0, 20, (config, value) -> config.minFood = value));

		root.then(ClientCommands.literal("mode")
				.then(choice("mode", "hold", config -> config.mode = FilonConfig.Mode.HOLD))
				.then(choice("mode", "toggle", config -> config.mode = FilonConfig.Mode.TOGGLE)));
		root.then(flag("tool", (config, value) -> config.requireCorrectTool = value));
		root.then(flag("diagonals", (config, value) -> config.diagonals = value));
		root.then(flag("floor", (config, value) -> config.protectFloor = value));
		root.then(flag("variants", (config, value) -> config.oreVariants = value));
		root.then(flag("preview", (config, value) -> config.preview = value));
		root.then(flag("highlight", (config, value) -> config.highlight = value));
		root.then(flag("replant", (config, value) -> config.replant = value));
		root.then(flag("queue", (config, value) -> config.queueOnClick = value));
		root.then(flag("fluids", (config, value) -> config.protectFluids = value));
		root.then(flag("full", (config, value) -> config.stopWhenFull = value));
		root.then(flag("autotool", (config, value) -> config.autoTool = value));
		root.then(ClientCommands.literal("size")
				.then(ClientCommands.argument("value", IntegerArgumentType.integer(1, 9)).executes(context -> {
					int raw = IntegerArgumentType.getInteger(context, "value");
					int value = raw % 2 == 0 ? raw + 1 : raw;
					return set(context.getSource(), "size", String.valueOf(value), config -> config.size = value);
				})));
		root.then(ClientCommands.literal("stats")
				.executes(context -> stats(context.getSource()))
				.then(ClientCommands.literal("reset").executes(context -> {
					FilonStats.reset();
					return done(context.getSource(), Component.translatable("filon.stats.reset"));
				})));
		LiteralArgumentBuilder<FabricClientCommandSource> shape = ClientCommands.literal("shape");
		for (MiningShape value : MiningShape.values()) {
			shape.then(choice("shape", value.id(), config -> config.shape = value));
		}
		root.then(shape);
		root.then(ClientCommands.literal("color")
				.then(ClientCommands.argument("rgb", StringArgumentType.greedyString())
						.suggests((context, builder) -> suggest(List.of(FilonConfig.DEFAULT_COLOR, "#FFB840", "#7CFF6B", "#FF5C8A", "#FFFFFF"), builder))
						.executes(context -> color(context.getSource(), StringArgumentType.getString(context, "rgb")))));

		root.then(ClientCommands.literal("list")
				.then(choice("list", "off", config -> config.listMode = FilonConfig.ListMode.OFF))
				.then(choice("list", "allow", config -> config.listMode = FilonConfig.ListMode.ALLOW))
				.then(choice("list", "deny", config -> config.listMode = FilonConfig.ListMode.DENY)));
		root.then(ClientCommands.literal("add")
				.executes(context -> addTargeted(context.getSource()))
				.then(ClientCommands.argument("block", StringArgumentType.greedyString()).suggests(BLOCKS)
						.executes(context -> add(context.getSource(), StringArgumentType.getString(context, "block")))));
		root.then(ClientCommands.literal("remove")
				.then(ClientCommands.argument("block", StringArgumentType.greedyString()).suggests(LISTED)
						.executes(context -> remove(context.getSource(), StringArgumentType.getString(context, "block")))));
		root.then(ClientCommands.literal("clear").executes(context -> {
			FilonClient.store().update(config -> config.blocks.clear());
			return done(context.getSource(), Component.translatable("filon.cmd.cleared"));
		}));

		root.then(ClientCommands.literal("reload").executes(context -> {
			ConfigStore.Poll poll = FilonClient.store().reload();
			FilonClient.report(poll, context.getSource().getPlayer());
			return poll == ConfigStore.Poll.INVALID ? 0 : Command.SINGLE_SUCCESS;
		}));
		root.then(ClientCommands.literal("reset").executes(context -> {
			FilonClient.store().set(new FilonConfig());
			return done(context.getSource(), Component.translatable("filon.cmd.reset"));
		}));
		dispatcher.register(root);
	}

	// ------------------------------------------------------------------ briques

	/**
	 * Propose les identifiants qui commencent par ce qui est déjà tapé, avec ou sans « minecraft: ».
	 * Écrit avec Brigadier seul : les aides de Minecraft pour ça changent de place d'une version à l'autre.
	 */
	static CompletableFuture<Suggestions> suggest(Iterable<String> ids, SuggestionsBuilder builder) {
		String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (String id : ids) {
			String bare = id.startsWith("#") ? id.substring(1) : id;
			String path = bare.substring(bare.indexOf(':') + 1);
			if (id.startsWith(typed) || bare.startsWith(typed) || path.startsWith(typed)) {
				builder.suggest(id);
			}
		}
		return builder.buildFuture();
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> number(String name, int min, int max, BiConsumer<FilonConfig, Integer> change) {
		return ClientCommands.literal(name)
				.then(ClientCommands.argument("value", IntegerArgumentType.integer(min, max)).executes(context -> {
					int value = IntegerArgumentType.getInteger(context, "value");
					return set(context.getSource(), name, String.valueOf(value), config -> change.accept(config, value));
				}));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> flag(String name, BiConsumer<FilonConfig, Boolean> change) {
		return ClientCommands.literal(name)
				.then(choice(name, "on", config -> change.accept(config, true)))
				.then(choice(name, "off", config -> change.accept(config, false)));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> choice(String name, String value, Consumer<FilonConfig> change) {
		return ClientCommands.literal(value).executes(context -> set(context.getSource(), name, value, change));
	}

	private static int set(FabricClientCommandSource source, String name, String value, Consumer<FilonConfig> change) {
		FilonClient.store().update(change);
		return done(source, Component.translatable("filon.cmd.set", name, value));
	}

	/** Confirme le changement, ou dit que le fichier n'a pas pu être écrit (le réglage vaut quand même). */
	private static int done(FabricClientCommandSource source, Component message) {
		source.sendFeedback(message);
		String error = FilonClient.store().lastError();
		if (error != null) {
			source.sendError(Component.translatable("filon.config.unsaved", error));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int color(FabricClientCommandSource source, String raw) {
		Integer rgb = FilonConfig.parseColor(raw);
		if (rgb == null) {
			source.sendError(Component.translatable("filon.cmd.badcolor", raw));
			return 0;
		}
		String value = FilonConfig.formatColor(rgb);
		return set(source, "color", value, config -> config.color = value);
	}

	/** L'écran de réglages, si YACL ou Cloth Config est installé (ouvert après la fermeture du tchat). */
	private static int openScreen(FabricClientCommandSource source) {
		if (!SettingsScreens.available()) {
			source.sendError(Component.translatable("filon.cmd.noscreen"));
			return 0;
		}
		Minecraft mc = source.getClient();
		mc.schedule(() -> Compat.openScreen(mc, SettingsScreens.create(null)));
		return Command.SINGLE_SUCCESS;
	}

	/** Ce que Filon a miné depuis le lancement du jeu. */
	private static int stats(FabricClientCommandSource source) {
		source.sendFeedback(Component.translatable("filon.stats", FilonStats.sessions(), FilonStats.blocks(), FilonStats.seconds()));
		for (String line : FilonStats.top(5)) {
			source.sendFeedback(Component.literal("  " + line));
		}
		return Command.SINGLE_SUCCESS;
	}

	// ------------------------------------------------------------------ état et aide

	private static int status(FabricClientCommandSource source) {
		FilonConfig config = FilonClient.config();
		String version = FabricLoader.getInstance().getModContainer("filon")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
		source.sendFeedback(Component.translatable("filon.cmd.status", version));
		source.sendFeedback(Component.literal("  shape " + config.shape.id() + " (").append(config.shape.displayName(config.size))
				.append(Component.literal(") · size " + config.size + " · replant " + onOff(config.replant) + " · queue " + onOff(config.queueOnClick))));
		source.sendFeedback(Component.literal("  fluids " + onOff(config.protectFluids) + " · full " + onOff(config.stopWhenFull)
				+ " · autotool " + onOff(config.autoTool)));
		source.sendFeedback(Component.literal("  max " + config.maxBlocks + " · mode " + lower(config.mode)
				+ " · tool " + onOff(config.requireCorrectTool) + " · diagonals " + onOff(config.diagonals)));
		source.sendFeedback(Component.literal("  floor " + onOff(config.protectFloor) + " · variants " + onOff(config.oreVariants)
				+ " · preview " + onOff(config.preview) + " · margin " + config.durabilityMargin + " · food " + config.minFood));
		source.sendFeedback(Component.literal("  highlight " + onOff(config.highlight) + " · color ")
				.append(Component.literal(config.color).withColor(config.rgb())));
		source.sendFeedback(Component.literal("  list " + lower(config.listMode) + " (" + config.blocks.size() + ")"
				+ (config.blocks.isEmpty() ? "" : " : " + String.join(", ", config.blocks))));
		return Command.SINGLE_SUCCESS;
	}

	private static int help(FabricClientCommandSource source) {
		source.sendFeedback(Component.translatable("filon.cmd.help"));
		return Command.SINGLE_SUCCESS;
	}

	private static String onOff(boolean value) {
		return value ? "on" : "off";
	}

	private static String lower(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	// ------------------------------------------------------------------ liste de blocs

	/** {@code /filon add} sans argument : le bloc visé. */
	private static int addTargeted(FabricClientCommandSource source) {
		Minecraft mc = source.getClient();
		BlockPos pos = Compat.targetedBlock(mc);
		if (pos == null || mc.level == null) {
			source.sendError(Component.translatable("filon.cmd.notarget"));
			return 0;
		}
		return add(source, BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).toString());
	}

	private static int add(FabricClientCommandSource source, String raw) {
		BlockEntry entry = BlockEntry.parse(raw);
		if (entry == null) {
			source.sendError(Component.translatable("filon.cmd.invalid", raw));
			return 0;
		}
		String text = entry.toString();
		if (!entry.tag() && !BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath(entry.namespace(), entry.path()))) {
			source.sendError(Component.translatable("filon.cmd.unknown", text));
			return 0;
		}
		if (FilonClient.config().blocks.contains(text)) {
			source.sendError(Component.translatable("filon.cmd.exists", text));
			return 0;
		}
		FilonClient.store().update(config -> config.blocks.add(text));
		done(source, Component.translatable("filon.cmd.added", text, FilonClient.config().blocks.size()));
		if (FilonClient.config().listMode == FilonConfig.ListMode.OFF) {
			source.sendFeedback(Component.translatable("filon.cmd.listoff"));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int remove(FabricClientCommandSource source, String raw) {
		BlockEntry entry = BlockEntry.parse(raw);
		String text = entry == null ? raw : entry.toString();
		if (!FilonClient.config().blocks.contains(text)) {
			source.sendError(Component.translatable("filon.cmd.missing", text));
			return 0;
		}
		FilonClient.store().update(config -> config.blocks.remove(text));
		return done(source, Component.translatable("filon.cmd.removed", text));
	}
}
