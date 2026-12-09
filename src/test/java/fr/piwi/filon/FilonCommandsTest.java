package fr.piwi.filon;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** L'auto-complétion de {@code /filon add} et {@code /filon remove}. */
class FilonCommandsTest {
	private static final List<String> IDS = List.of(
			"minecraft:iron_ore", "minecraft:deepslate_iron_ore", "minecraft:stone", "#minecraft:logs", "somemod:tin_ore");

	private static List<String> suggestions(String typed) {
		String input = "/filon add " + typed;
		SuggestionsBuilder builder = new SuggestionsBuilder(input, input.length() - typed.length());
		return FilonCommands.suggest(IDS, builder).join().getList().stream().map(Suggestion::getText).toList();
	}

	@Test
	void sansRienTaperToutEstPropose() {
		assertEquals(IDS.size(), suggestions("").size());
	}

	@Test
	void leNomSeulSuffit() {
		assertEquals(List.of("minecraft:iron_ore"), suggestions("iron"));
		assertEquals(List.of("somemod:tin_ore"), suggestions("tin"));
	}

	@Test
	void avecLEspaceDeNoms() {
		assertEquals(List.of("minecraft:stone"), suggestions("minecraft:st"));
		assertEquals(List.of("minecraft:stone"), suggestions("Minecraft:ST"));
	}

	@Test
	void lesTagsAvecOuSansDiese() {
		assertEquals(List.of("#minecraft:logs"), suggestions("#"));
		assertEquals(List.of("#minecraft:logs"), suggestions("#minecraft:l"));
		assertEquals(List.of("#minecraft:logs"), suggestions("logs"));
	}

	@Test
	void rienNeCorrespond() {
		assertEquals(List.of(), suggestions("diamant"));
	}
}
