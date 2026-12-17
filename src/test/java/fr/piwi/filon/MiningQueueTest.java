package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La file des blocs à miner, sur des tables de positions. */
class MiningQueueTest {
	private static final Vec3 EYE = new Vec3(0.5, 65.6, 0.5);

	@Test
	void leBlocLePlusProcheAPorteeSortEnPremier() {
		MiningQueue queue = new MiningQueue();
		queue.add(new BlockPos(0, 64, 5), Blocks.STONE);
		queue.add(new BlockPos(0, 64, 2), Blocks.STONE);
		queue.add(new BlockPos(0, 64, 1), Blocks.STONE);
		assertEquals(new BlockPos(0, 64, 1), queue.nearest(EYE, pos -> true, pos -> false));
		// Hors de portée ou à sauter (lave à côté…) : on prend le suivant.
		assertEquals(new BlockPos(0, 64, 2), queue.nearest(EYE, pos -> pos.getZ() > 1, pos -> false));
		assertEquals(new BlockPos(0, 64, 5), queue.nearest(EYE, pos -> true, pos -> pos.getZ() < 5));
		assertNull(queue.nearest(EYE, pos -> false, pos -> false));
		// Pour la flèche : le plus proche même hors de portée.
		assertEquals(new BlockPos(0, 64, 1), queue.nearestAnywhere(EYE));
	}

	@Test
	void unBlocDejaDansLaFileNestPasAjouteDeuxFois() {
		MiningQueue queue = new MiningQueue();
		assertTrue(queue.add(new BlockPos(1, 2, 3), Blocks.STONE));
		assertFalse(queue.add(new BlockPos(1, 2, 3), Blocks.DIRT));
		assertEquals(Blocks.STONE, queue.expected(new BlockPos(1, 2, 3)), "le bloc attendu reste le premier");
		assertEquals(1, queue.size());
	}

	@Test
	void lesBlocsCassesQuittentLaFile() {
		MiningQueue queue = new MiningQueue();
		queue.add(new BlockPos(0, 0, 0), Blocks.IRON_ORE);
		queue.add(new BlockPos(0, 1, 0), Blocks.IRON_ORE);
		queue.add(new BlockPos(0, 2, 0), Blocks.GRAVEL);
		Map<BlockPos, Block> world = Map.of(new BlockPos(0, 0, 0), Blocks.IRON_ORE, new BlockPos(0, 2, 0), Blocks.STONE);
		assertEquals(2, queue.dropGone((pos, expected) -> world.get(pos) == expected));
		assertEquals(List.of(new BlockPos(0, 0, 0)), List.copyOf(queue.positions()));
	}

	@Test
	void unClicDroitRetireUnBlocOuSonGroupe() {
		MiningQueue queue = new MiningQueue();
		List<BlockPos> gold = List.of(new BlockPos(0, 0, 0), new BlockPos(0, 1, 0), new BlockPos(1, 2, 0));
		List<BlockPos> iron = List.of(new BlockPos(0, -1, 0), new BlockPos(5, 0, 0));
		gold.forEach(pos -> queue.add(pos, Blocks.GOLD_ORE));
		iron.forEach(pos -> queue.add(pos, Blocks.IRON_ORE));
		assertEquals(0, queue.removeGroup(new BlockPos(9, 9, 9), true), "hors de la file : rien");
		assertEquals(1, queue.removeGroup(new BlockPos(5, 0, 0), false));
		// Accroupi : tout l'or relié (en diagonale compris) part, le fer collé reste.
		assertEquals(3, queue.removeGroup(new BlockPos(0, 1, 0), true));
		assertEquals(List.of(new BlockPos(0, -1, 0)), List.copyOf(queue.positions()));
	}

	/** Sur des files tirées au hasard : le plus proche choisi l'est vraiment, et jamais un bloc exclu. */
	@Test
	void lePlusProcheEstToujoursLeMinimum() {
		RandomShapes.forAll(1000, 9, 120, pos -> false, (cells, salt) -> {
			Random random = new Random(salt);
			MiningQueue queue = new MiningQueue();
			cells.forEach(pos -> queue.add(pos, Blocks.STONE));
			Vec3 eye = new Vec3(random.nextDouble() * 9, random.nextDouble() * 9, random.nextDouble() * 9);
			Set<BlockPos> excluded = new HashSet<>();
			for (BlockPos pos : cells) {
				if (random.nextInt(3) == 0) {
					excluded.add(pos);
				}
			}
			BlockPos chosen = queue.nearest(eye, pos -> true, excluded::contains);
			double best = Double.MAX_VALUE;
			for (BlockPos pos : cells) {
				if (!excluded.contains(pos)) {
					best = Math.min(best, Vec3.atCenterOf(pos).distanceToSqr(eye));
				}
			}
			if (chosen == null) {
				assertTrue(excluded.containsAll(cells));
			} else {
				assertFalse(excluded.contains(chosen));
				assertEquals(best, Vec3.atCenterOf(chosen).distanceToSqr(eye), 1e-9);
			}
		});
	}
}
