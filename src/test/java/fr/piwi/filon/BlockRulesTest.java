package fr.piwi.filon;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les règles qui regardent de vrais blocs : on charge les registres du jeu, sans ouvrir de client. */
class BlockRulesTest {
	@BeforeAll
	static void registres() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static BlockState state(net.minecraft.world.level.block.Block block) {
		return block.defaultBlockState();
	}

	private static BlockFilter filter(String json) {
		return new BlockFilter(FilonConfig.fromJson(json));
	}

	@Test
	void memeBlocMemeFilon() {
		assertTrue(VeinFinder.sameKind(state(Blocks.OAK_LOG), state(Blocks.OAK_LOG), true));
		assertFalse(VeinFinder.sameKind(state(Blocks.OAK_LOG), state(Blocks.BIRCH_LOG), true));
		assertFalse(VeinFinder.sameKind(state(Blocks.IRON_ORE), state(Blocks.AIR), true));
	}

	@Test
	void mineraiEtDeepslateSelonLeReglage() {
		assertTrue(VeinFinder.sameKind(state(Blocks.IRON_ORE), state(Blocks.DEEPSLATE_IRON_ORE), true));
		assertTrue(VeinFinder.sameKind(state(Blocks.DEEPSLATE_DIAMOND_ORE), state(Blocks.DIAMOND_ORE), true));
		assertFalse(VeinFinder.sameKind(state(Blocks.IRON_ORE), state(Blocks.DEEPSLATE_IRON_ORE), false));
		assertFalse(VeinFinder.sameKind(state(Blocks.IRON_ORE), state(Blocks.GOLD_ORE), true));
		assertFalse(VeinFinder.sameKind(state(Blocks.IRON_ORE), state(Blocks.COAL_ORE), true));
	}

	@Test
	void listeDesactivee() {
		BlockFilter filter = filter("{\"listMode\": \"off\", \"blocks\": [\"stone\"]}");
		assertTrue(filter.allows(state(Blocks.STONE)));
		assertTrue(filter.allows(state(Blocks.IRON_ORE)));
	}

	@Test
	void listeDAutorisation() {
		BlockFilter filter = filter("{\"listMode\": \"allow\", \"blocks\": [\"iron_ore\", \"minecraft:oak_log\"]}");
		assertTrue(filter.allows(state(Blocks.IRON_ORE)));
		assertTrue(filter.allows(state(Blocks.OAK_LOG)));
		assertFalse(filter.allows(state(Blocks.DEEPSLATE_IRON_ORE)), "la variante deepslate doit être listée à part");
		assertFalse(filter.allows(state(Blocks.STONE)));
	}

	@Test
	void listeDExclusion() {
		BlockFilter filter = filter("{\"listMode\": \"deny\", \"blocks\": [\"stone\", \"deepslate\"]}");
		assertFalse(filter.allows(state(Blocks.STONE)));
		assertFalse(filter.allows(state(Blocks.DEEPSLATE)));
		assertTrue(filter.allows(state(Blocks.COBBLESTONE)));
		assertTrue(filter.allows(state(Blocks.DIAMOND_ORE)));
	}

	@Test
	void uneListeVideNAutoriseRienOuToutSelonLeMode() {
		assertFalse(filter("{\"listMode\": \"allow\"}").allows(state(Blocks.STONE)));
		assertTrue(filter("{\"listMode\": \"deny\"}").allows(state(Blocks.STONE)));
	}
}
