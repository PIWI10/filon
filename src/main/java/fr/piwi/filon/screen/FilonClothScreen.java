package fr.piwi.filon.screen;

import fr.piwi.filon.FilonClient;
import fr.piwi.filon.FilonConfig;
import fr.piwi.filon.MiningShape;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Locale;

/**
 * L'écran de réglages construit avec Cloth Config, pour les instances qui l'ont et pas YACL (Lunar).
 * Mêmes réglages, mêmes textes que {@link FilonConfigScreen} : une copie des réglages est modifiée et
 * mise en service d'un coup à l'enregistrement.
 */
final class FilonClothScreen {
	private FilonClothScreen() {
	}

	static Screen create(Screen parent) {
		FilonConfig defaults = new FilonConfig();
		FilonConfig draft = FilonClient.config().copy();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.translatable("filon.screen.title"))
				.setSavingRunnable(() -> FilonClient.store().set(draft.copy()));
		ConfigEntryBuilder entries = builder.entryBuilder();

		ConfigCategory mining = builder.getOrCreateCategory(Component.translatable("filon.screen.mining"));
		mining.addEntry(entries.startEnumSelector(Component.translatable("filon.screen.shape"), MiningShape.class, draft.shape)
				.setDefaultValue(defaults.shape)
				.setEnumNameProvider(shape -> ((MiningShape) shape).displayName(draft.size))
				.setTooltip(tip("filon.screen.shape.desc"))
				.setSaveConsumer(value -> draft.shape = value)
				.build());
		mining.addEntry(entries.startEnumSelector(Component.translatable("filon.screen.mode"), FilonConfig.Mode.class, draft.mode)
				.setDefaultValue(defaults.mode)
				.setEnumNameProvider(mode -> Component.translatable("filon.screen.mode." + mode.name().toLowerCase(Locale.ROOT)))
				.setTooltip(tip("filon.screen.mode.desc"))
				.setSaveConsumer(value -> draft.mode = value)
				.build());
		mining.addEntry(entries.startIntField(Component.translatable("filon.screen.max"), draft.maxBlocks)
				.setDefaultValue(defaults.maxBlocks).setMin(1).setMax(FilonConfig.MAX_BLOCKS_LIMIT)
				.setTooltip(tip("filon.screen.max.desc"))
				.setSaveConsumer(value -> draft.maxBlocks = value)
				.build());
		mining.addEntry(entries.startIntSlider(Component.translatable("filon.screen.size"), draft.size, 1, 9)
				.setDefaultValue(defaults.size)
				.setTooltip(tip("filon.screen.size.desc"))
				.setSaveConsumer(value -> draft.size = value % 2 == 0 ? value + 1 : value)
				.build());
		mining.addEntry(flag(entries, "filon.screen.queue", draft.queueOnClick, defaults.queueOnClick, value -> draft.queueOnClick = value));
		mining.addEntry(flag(entries, "filon.screen.diagonals", draft.diagonals, defaults.diagonals, value -> draft.diagonals = value));
		mining.addEntry(flag(entries, "filon.screen.variants", draft.oreVariants, defaults.oreVariants, value -> draft.oreVariants = value));
		SubCategoryBuilder safety = entries.startSubCategory(Component.translatable("filon.screen.safety"));
		safety.setExpanded(true);
		safety.add(flag(entries, "filon.screen.tool", draft.requireCorrectTool, defaults.requireCorrectTool, value -> draft.requireCorrectTool = value));
		safety.add(flag(entries, "filon.screen.floor", draft.protectFloor, defaults.protectFloor, value -> draft.protectFloor = value));
		safety.add(flag(entries, "filon.screen.fluids", draft.protectFluids, defaults.protectFluids, value -> draft.protectFluids = value));
		safety.add(flag(entries, "filon.screen.full", draft.stopWhenFull, defaults.stopWhenFull, value -> draft.stopWhenFull = value));
		safety.add(flag(entries, "filon.screen.autotool", draft.autoTool, defaults.autoTool, value -> draft.autoTool = value));
		safety.add(entries.startIntField(Component.translatable("filon.screen.margin"), draft.durabilityMargin)
				.setDefaultValue(defaults.durabilityMargin).setMin(0)
				.setTooltip(tip("filon.screen.margin.desc"))
				.setSaveConsumer(value -> draft.durabilityMargin = value)
				.build());
		safety.add(entries.startIntSlider(Component.translatable("filon.screen.food"), draft.minFood, 0, 20)
				.setDefaultValue(defaults.minFood)
				.setTooltip(tip("filon.screen.food.desc"))
				.setSaveConsumer(value -> draft.minFood = value)
				.build());
		mining.addEntry(safety.build());

		ConfigCategory display = builder.getOrCreateCategory(Component.translatable("filon.screen.display"));
		display.addEntry(flag(entries, "filon.screen.preview", draft.preview, defaults.preview, value -> draft.preview = value));
		display.addEntry(flag(entries, "filon.screen.highlight", draft.highlight, defaults.highlight, value -> draft.highlight = value));
		display.addEntry(entries.startColorField(Component.translatable("filon.screen.color"), draft.rgb())
				.setDefaultValue(defaults.rgb())
				.setTooltip(tip("filon.screen.color.desc"))
				.setSaveConsumer(value -> draft.color = FilonConfig.formatColor(value))
				.build());
		display.addEntry(flag(entries, "filon.screen.replant", draft.replant, defaults.replant, value -> draft.replant = value));

		ConfigCategory blocks = builder.getOrCreateCategory(Component.translatable("filon.screen.blocks"));
		blocks.addEntry(entries.startEnumSelector(Component.translatable("filon.screen.list"), FilonConfig.ListMode.class, draft.listMode)
				.setDefaultValue(defaults.listMode)
				.setEnumNameProvider(mode -> Component.translatable("filon.screen.list." + mode.name().toLowerCase(Locale.ROOT)))
				.setTooltip(tip("filon.screen.list.desc"))
				.setSaveConsumer(value -> draft.listMode = value)
				.build());
		blocks.addEntry(entries.startStrList(Component.translatable("filon.screen.entries"), new ArrayList<>(draft.blocks))
				.setDefaultValue(new ArrayList<>())
				.setExpanded(true)
				.setTooltip(tip("filon.screen.entries.desc"))
				.setSaveConsumer(value -> draft.blocks = new ArrayList<>(value))
				.build());
		return builder.build();
	}

	private static me.shedaniel.clothconfig2.api.AbstractConfigListEntry<?> flag(ConfigEntryBuilder entries, String key, boolean value, boolean byDefault,
			java.util.function.Consumer<Boolean> save) {
		return entries.startBooleanToggle(Component.translatable(key), value)
				.setDefaultValue(byDefault)
				.setTooltip(tip(key + ".desc"))
				.setSaveConsumer(save)
				.build();
	}

	private static Component[] tip(String key) {
		return new Component[] {Component.translatable(key)};
	}
}
