package fr.piwi.filon;

import com.google.gson.JsonParseException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilonConfigTest {
	@Test
	void unObjetVideDonneLesValeursParDefaut() {
		FilonConfig config = FilonConfig.fromJson("{}");
		assertEquals(64, config.maxBlocks);
		assertEquals(FilonConfig.Mode.HOLD, config.mode);
		assertEquals(2, config.durabilityMargin);
		assertTrue(config.protectFloor);
		assertTrue(config.requireCorrectTool);
		assertTrue(config.diagonals);
		assertTrue(config.oreVariants);
		assertEquals(0, config.minFood);
		assertTrue(config.preview);
		assertEquals(FilonConfig.ListMode.OFF, config.listMode);
		assertTrue(config.blocks.isEmpty());
		assertTrue(config.highlight);
		assertTrue(config.queueOnClick);
		assertEquals(FilonConfig.DEFAULT_COLOR, config.color);
	}

	@Test
	void laCouleurEstLueEtRemiseAuPropre() {
		assertEquals("#FF8800", FilonConfig.fromJson("{\"color\": \"ff8800\"}").color);
		assertEquals(0xFF8800, FilonConfig.fromJson("{\"color\": \"#ff8800\"}").rgb());
		// Une couleur illisible reprend la couleur par défaut au lieu de faire échouer tout le fichier.
		assertEquals(FilonConfig.DEFAULT_COLOR, FilonConfig.fromJson("{\"color\": \"orange\"}").color);
		assertEquals(FilonConfig.DEFAULT_COLOR, FilonConfig.fromJson("{\"color\": \"#12345\"}").color);
		assertNull(FilonConfig.parseColor("#GG0000"));
		assertEquals("#00000A", FilonConfig.formatColor(10));
	}

	@Test
	void lesAnciennesClesFrancaisesSontEncoreLues() {
		FilonConfig config = FilonConfig.fromJson("{\"maxBlocs\": 128, \"margeDurabilite\": 5, \"protegerSol\": false}");
		assertEquals(128, config.maxBlocks);
		assertEquals(5, config.durabilityMargin);
		assertFalse(config.protectFloor);
	}

	@Test
	void lesValeursHorsBornesSontRamenees() {
		FilonConfig config = FilonConfig.fromJson("{\"maxBlocks\": 5000, \"durabilityMargin\": -3, \"minFood\": 50}");
		assertEquals(FilonConfig.MAX_BLOCKS_LIMIT, config.maxBlocks);
		assertEquals(0, config.durabilityMargin);
		assertEquals(20, config.minFood);
		assertEquals(1, FilonConfig.fromJson("{\"maxBlocks\": 0}").maxBlocks);
	}

	@Test
	void lesModesSEcriventEnMinuscules() {
		FilonConfig config = FilonConfig.fromJson("{\"mode\": \"toggle\", \"listMode\": \"deny\"}");
		assertEquals(FilonConfig.Mode.TOGGLE, config.mode);
		assertEquals(FilonConfig.ListMode.DENY, config.listMode);
		String json = config.toJson();
		assertTrue(json.contains("\"mode\": \"toggle\""), json);
		assertTrue(json.contains("\"listMode\": \"deny\""), json);
		assertTrue(json.contains("\"maxBlocks\": 64"), json);
		assertFalse(json.contains("maxBlocs"), "on écrit les clés anglaises");
	}

	@Test
	void unModeInconnuReprendLeDefaut() {
		FilonConfig config = FilonConfig.fromJson("{\"mode\": \"n'importe quoi\", \"listMode\": null, \"blocks\": null}");
		assertEquals(FilonConfig.Mode.HOLD, config.mode);
		assertEquals(FilonConfig.ListMode.OFF, config.listMode);
		assertTrue(config.blocks.isEmpty());
	}

	@Test
	void laListeDeBlocsEstNettoyee() {
		FilonConfig config = FilonConfig.fromJson(
				"{\"blocks\": [\" Minecraft:Stone \", \"stone\", \"#logs\", \"pas un bloc !\", null, \"somemod:tin_ore\"]}");
		assertEquals(List.of("minecraft:stone", "#minecraft:logs", "somemod:tin_ore"), config.blocks);
	}

	@Test
	void unJsonIllisibleLeveUneErreur() {
		assertThrows(JsonParseException.class, () -> FilonConfig.fromJson("{\"maxBlocks\": 12"));
		assertThrows(JsonParseException.class, () -> FilonConfig.fromJson("{\"maxBlocks\": \"beaucoup\"}"));
		assertThrows(JsonParseException.class, () -> FilonConfig.fromJson("[1, 2, 3]"));
	}

	@Test
	void unFichierVideDonneLesValeursParDefaut() {
		assertEquals(64, FilonConfig.fromJson("").maxBlocks);
	}

	@Test
	void laCopieEstIndependante() {
		FilonConfig config = FilonConfig.fromJson("{\"blocks\": [\"stone\"], \"mode\": \"toggle\"}");
		FilonConfig copy = config.copy();
		copy.blocks.add("minecraft:dirt");
		copy.maxBlocks = 3;
		assertEquals(List.of("minecraft:stone"), config.blocks);
		assertEquals(64, config.maxBlocks);
		assertEquals(FilonConfig.Mode.TOGGLE, copy.mode);
	}

	@Test
	void lesEntreesDeBlocs() {
		assertEquals(new BlockEntry(false, "minecraft", "iron_ore"), BlockEntry.parse("iron_ore"));
		assertEquals(new BlockEntry(false, "minecraft", "iron_ore"), BlockEntry.parse("  MINECRAFT:Iron_Ore "));
		assertEquals(new BlockEntry(true, "minecraft", "logs"), BlockEntry.parse("#logs"));
		assertEquals(new BlockEntry(true, "c", "ores/iron"), BlockEntry.parse("#c:ores/iron"));
		assertEquals("#c:ores/iron", BlockEntry.parse("#c:ores/iron").toString());
		assertEquals("minecraft:stone", BlockEntry.parse("stone").toString());
		assertNull(BlockEntry.parse(null));
		assertNull(BlockEntry.parse(""));
		assertNull(BlockEntry.parse("#"));
		assertNull(BlockEntry.parse("minecraft:"));
		assertNull(BlockEntry.parse(":stone"));
		assertNull(BlockEntry.parse("deux mots"));
		assertNull(BlockEntry.parse("a:b:c"));
		assertNull(BlockEntry.parse("espace/interdit:stone"));
	}
}
