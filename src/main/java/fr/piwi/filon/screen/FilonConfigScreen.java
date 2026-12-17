package fr.piwi.filon.screen;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.ListOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import fr.piwi.filon.FilonClient;
import fr.piwi.filon.FilonConfig;
import fr.piwi.filon.MiningShape;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * L'écran de réglages, construit avec YetAnotherConfigLib. Facultatif : cette classe n'est chargée que
 * si YACL est installé (voir {@link SettingsScreens}). Il modifie une copie des réglages
 * et la met en service d'un coup à l'enregistrement, comme les commandes et le fichier.
 */
final class FilonConfigScreen {
	private FilonConfigScreen() {
	}

	static Screen create(Screen parent) {
		FilonConfig defaults = new FilonConfig();
		FilonConfig draft = FilonClient.config().copy();
		return YetAnotherConfigLib.createBuilder()
				.title(Component.translatable("filon.screen.title"))
				.category(ConfigCategory.createBuilder()
						.name(Component.translatable("filon.screen.mining"))
						.option(Option.<MiningShape>createBuilder()
								.name(Component.translatable("filon.screen.shape"))
								.description(describe("filon.screen.shape.desc"))
								.binding(defaults.shape, () -> draft.shape, value -> draft.shape = value)
								.controller(option -> EnumControllerBuilder.create(option).enumClass(MiningShape.class)
										.formatValue(shape -> shape.displayName(draft.size)))
								.build())
						.option(Option.<FilonConfig.Mode>createBuilder()
								.name(Component.translatable("filon.screen.mode"))
								.description(describe("filon.screen.mode.desc"))
								.binding(defaults.mode, () -> draft.mode, value -> draft.mode = value)
								.controller(option -> EnumControllerBuilder.create(option).enumClass(FilonConfig.Mode.class)
										.formatValue(mode -> Component.translatable("filon.screen.mode." + mode.name().toLowerCase(Locale.ROOT))))
								.build())
						.option(Option.<Integer>createBuilder()
								.name(Component.translatable("filon.screen.max"))
								.description(describe("filon.screen.max.desc"))
								.binding(defaults.maxBlocks, () -> draft.maxBlocks, value -> draft.maxBlocks = value)
								.controller(option -> IntegerFieldControllerBuilder.create(option).range(1, FilonConfig.MAX_BLOCKS_LIMIT))
								.build())
						.option(flag("filon.screen.queue", defaults.queueOnClick, () -> draft.queueOnClick, value -> draft.queueOnClick = value))
						.option(flag("filon.screen.diagonals", defaults.diagonals, () -> draft.diagonals, value -> draft.diagonals = value))
						.option(flag("filon.screen.variants", defaults.oreVariants, () -> draft.oreVariants, value -> draft.oreVariants = value))
						.option(Option.<Integer>createBuilder()
								.name(Component.translatable("filon.screen.size"))
								.description(describe("filon.screen.size.desc"))
								.binding(defaults.size, () -> draft.size, value -> draft.size = value % 2 == 0 ? value + 1 : value)
								.controller(option -> IntegerSliderControllerBuilder.create(option).range(1, 9).step(2))
								.build())
						.group(OptionGroup.createBuilder()
								.name(Component.translatable("filon.screen.safety"))
								.option(flag("filon.screen.tool", defaults.requireCorrectTool, () -> draft.requireCorrectTool, value -> draft.requireCorrectTool = value))
								.option(flag("filon.screen.floor", defaults.protectFloor, () -> draft.protectFloor, value -> draft.protectFloor = value))
								.option(flag("filon.screen.fluids", defaults.protectFluids, () -> draft.protectFluids, value -> draft.protectFluids = value))
								.option(flag("filon.screen.full", defaults.stopWhenFull, () -> draft.stopWhenFull, value -> draft.stopWhenFull = value))
								.option(flag("filon.screen.autotool", defaults.autoTool, () -> draft.autoTool, value -> draft.autoTool = value))
								.option(Option.<Integer>createBuilder()
										.name(Component.translatable("filon.screen.margin"))
										.description(describe("filon.screen.margin.desc"))
										.binding(defaults.durabilityMargin, () -> draft.durabilityMargin, value -> draft.durabilityMargin = value)
										.controller(option -> IntegerFieldControllerBuilder.create(option).min(0))
										.build())
								.option(Option.<Integer>createBuilder()
										.name(Component.translatable("filon.screen.food"))
										.description(describe("filon.screen.food.desc"))
										.binding(defaults.minFood, () -> draft.minFood, value -> draft.minFood = value)
										.controller(option -> IntegerSliderControllerBuilder.create(option).range(0, 20).step(1))
										.build())
								.build())
						.build())
				.category(ConfigCategory.createBuilder()
						.name(Component.translatable("filon.screen.display"))
						.option(flag("filon.screen.preview", defaults.preview, () -> draft.preview, value -> draft.preview = value))
						.option(flag("filon.screen.highlight", defaults.highlight, () -> draft.highlight, value -> draft.highlight = value))
						.option(Option.<Color>createBuilder()
								.name(Component.translatable("filon.screen.color"))
								.description(describe("filon.screen.color.desc"))
								.binding(new Color(defaults.rgb()), () -> new Color(draft.rgb()), value -> draft.color = FilonConfig.formatColor(value.getRGB()))
								.controller(ColorControllerBuilder::create)
								.build())
						.option(flag("filon.screen.replant", defaults.replant, () -> draft.replant, value -> draft.replant = value))
						.build())
				.category(ConfigCategory.createBuilder()
						.name(Component.translatable("filon.screen.blocks"))
						.option(Option.<FilonConfig.ListMode>createBuilder()
								.name(Component.translatable("filon.screen.list"))
								.description(describe("filon.screen.list.desc"))
								.binding(defaults.listMode, () -> draft.listMode, value -> draft.listMode = value)
								.controller(option -> EnumControllerBuilder.create(option).enumClass(FilonConfig.ListMode.class)
										.formatValue(mode -> Component.translatable("filon.screen.list." + mode.name().toLowerCase(Locale.ROOT))))
								.build())
						.group(ListOption.<String>createBuilder()
								.name(Component.translatable("filon.screen.entries"))
								.description(describe("filon.screen.entries.desc"))
								.binding(List.of(), () -> draft.blocks, value -> draft.blocks = new ArrayList<>(value))
								.controller(StringControllerBuilder::create)
								.initial("minecraft:stone")
								.build())
						.build())
				.save(() -> FilonClient.store().set(draft.copy()))
				.build()
				.generateScreen(parent);
	}

	private static Option<Boolean> flag(String key, boolean byDefault, Supplier<Boolean> getter, Consumer<Boolean> setter) {
		return Option.<Boolean>createBuilder()
				.name(Component.translatable(key))
				.description(describe(key + ".desc"))
				.binding(byDefault, getter, setter)
				.controller(TickBoxControllerBuilder::create)
				.build();
	}

	private static OptionDescription describe(String key) {
		return OptionDescription.of(Component.translatable(key));
	}
}
