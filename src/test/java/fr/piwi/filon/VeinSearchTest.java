package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La recherche du filon sur de petits mondes décrits par un ensemble de positions. */
class VeinSearchTest {
	private static final BlockPos ORIGIN = new BlockPos(0, 64, 0);

	private static Set<BlockPos> world(BlockPos... ore) {
		return new HashSet<>(List.of(ore));
	}

	@Test
	void suitUneLigneDuPlusProcheAuPlusLoin() {
		Set<BlockPos> ore = world(ORIGIN, ORIGIN.east(), ORIGIN.east(2), ORIGIN.east(3));
		List<BlockPos> vein = VeinSearch.find(ORIGIN, 64, true, ore::contains);
		assertEquals(List.of(ORIGIN.east(), ORIGIN.east(2), ORIGIN.east(3)), vein);
	}

	@Test
	void neRenvoieJamaisLeBlocDeDepart() {
		List<BlockPos> asked = new ArrayList<>();
		Set<BlockPos> ore = world(ORIGIN, ORIGIN.above());
		List<BlockPos> vein = VeinSearch.find(ORIGIN, 64, true, pos -> {
			asked.add(pos);
			return ore.contains(pos);
		});
		assertEquals(List.of(ORIGIN.above()), vein);
		assertFalse(asked.contains(ORIGIN), "le bloc de départ est déjà cassé : on ne le teste pas");
		assertEquals(asked.size(), new HashSet<>(asked).size(), "chaque position n'est testée qu'une fois");
	}

	@Test
	void sArreteAuMaximum() {
		Set<BlockPos> ore = new HashSet<>();
		for (int x = 0; x < 100; x++) {
			ore.add(ORIGIN.east(x));
		}
		assertEquals(10, VeinSearch.find(ORIGIN, 10, true, ore::contains).size());
		assertEquals(99, VeinSearch.find(ORIGIN, 1000, true, ore::contains).size());
		assertTrue(VeinSearch.find(ORIGIN, 0, true, ore::contains).isEmpty());
		assertTrue(VeinSearch.find(ORIGIN, -5, true, ore::contains).isEmpty());
	}

	@Test
	void ignoreUnBlocIsole() {
		Set<BlockPos> ore = world(ORIGIN, ORIGIN.east(), ORIGIN.east(3));
		assertEquals(List.of(ORIGIN.east()), VeinSearch.find(ORIGIN, 64, true, ore::contains));
	}

	@Test
	void lesDiagonalesRelientParLesAretesEtLesCoins() {
		BlockPos edge = ORIGIN.offset(1, 1, 0);
		BlockPos corner = ORIGIN.offset(-1, -1, -1);
		Set<BlockPos> ore = world(ORIGIN, edge, corner);

		assertEquals(Set.of(edge, corner), new HashSet<>(VeinSearch.find(ORIGIN, 64, true, ore::contains)));
		assertTrue(VeinSearch.find(ORIGIN, 64, false, ore::contains).isEmpty(), "faces seulement : ni arête ni coin");
	}

	@Test
	void sansDiagonalesLesFacesSuffisent() {
		Set<BlockPos> ore = world(ORIGIN, ORIGIN.above(), ORIGIN.above().north(), ORIGIN.above().north().west());
		assertEquals(3, VeinSearch.find(ORIGIN, 64, false, ore::contains).size());
	}

	@Test
	void unMineraiEtSaVersionDeepslateFontUnSeulFilon() {
		assertTrue(VeinSearch.sameOre("block.minecraft.iron_ore", "block.minecraft.deepslate_iron_ore"));
		assertTrue(VeinSearch.sameOre("block.minecraft.deepslate_diamond_ore", "block.minecraft.diamond_ore"));
		assertTrue(VeinSearch.sameOre("block.somemod.deepslate_tin_ore", "block.somemod.tin_ore"));
		assertFalse(VeinSearch.sameOre("block.minecraft.iron_ore", "block.minecraft.gold_ore"));
		assertFalse(VeinSearch.sameOre("block.minecraft.deepslate", "block.minecraft.cobbled_deepslate"));
		assertFalse(VeinSearch.sameOre("block.minecraft.stone", "block.minecraft.stone"), "seuls les minerais sont regroupés");
	}
}
