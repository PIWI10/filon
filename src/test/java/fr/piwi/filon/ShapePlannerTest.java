package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Les formes de minage sur des mondes décrits par des ensembles de positions. */
class ShapePlannerTest {
	private static final BlockPos O = new BlockPos(0, 64, 0);
	/** Le joueur regarde vers le nord (−Z) et frappe la face sud du bloc. */
	private static final Direction FACE = Direction.SOUTH;
	private static final Predicate<BlockPos> ALL = pos -> true;

	private static ShapePlanner.Hit hit(int max) {
		return new ShapePlanner.Hit(O, FACE, Direction.NORTH, O.getY(), max, true);
	}

	@Test
	void unTunnelEstFaitDeCouchesDeTroisSurTrois() {
		List<BlockPos> tunnel = ShapePlanner.plan(MiningShape.TUNNEL, hit(64), ALL, ALL);
		assertEquals(63, tunnel.size());
		for (BlockPos pos : tunnel) {
			assertTrue(Math.abs(pos.getX()) <= 1 && Math.abs(pos.getY() - 64) <= 1, "hors de la section 3×3 : " + pos);
			assertTrue(pos.getZ() <= 0, "le tunnel doit s'enfoncer vers le nord : " + pos);
		}
		// Première couche : les 8 voisins du bloc cassé, avant tout bloc de la couche suivante.
		assertTrue(tunnel.subList(0, 8).stream().allMatch(pos -> pos.getZ() == 0));
		assertEquals(-7, tunnel.stream().mapToInt(BlockPos::getZ).min().orElseThrow());
	}

	@Test
	void leTunnelSauteLAirEtLesBlocsInterdits() {
		Set<BlockPos> blocked = Set.of(O.above(), O.north());
		List<BlockPos> tunnel = ShapePlanner.plan(MiningShape.TUNNEL, hit(20), pos -> !blocked.contains(pos), ALL);
		assertEquals(19, tunnel.size());
		assertFalse(tunnel.contains(O.above()));
		assertFalse(tunnel.contains(O.north()));
	}

	@Test
	void unTunnelFrappeParLeHautDescend() {
		ShapePlanner.Hit top = new ShapePlanner.Hit(O, Direction.UP, Direction.NORTH, 65, 27, true);
		List<BlockPos> shaft = ShapePlanner.plan(MiningShape.TUNNEL, top, ALL, ALL);
		assertEquals(26, shaft.size());
		assertTrue(shaft.stream().allMatch(pos -> pos.getY() <= 64 && pos.getY() >= 62), "puits de trois couches vers le bas : " + shaft);
	}

	@Test
	void laTailleDonneLaSectionDuTunnelEtDuCarre() {
		ShapePlanner.Hit five = new ShapePlanner.Hit(O, FACE, Direction.NORTH, O.getY(), 1000, true, 5);
		List<BlockPos> square = ShapePlanner.plan(MiningShape.SQUARE, five, ALL, ALL);
		assertEquals(24, square.size());
		assertTrue(square.stream().allMatch(pos -> Math.abs(pos.getX()) <= 2 && Math.abs(pos.getY() - 64) <= 2 && pos.getZ() == 0));
		ShapePlanner.Hit one = new ShapePlanner.Hit(O, FACE, Direction.NORTH, O.getY(), 6, true, 1);
		assertEquals(List.of(O.north(), O.north(2), O.north(3), O.north(4), O.north(5)), ShapePlanner.plan(MiningShape.TUNNEL, one, ALL, ALL));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
				() -> new ShapePlanner.Hit(O, FACE, Direction.NORTH, O.getY(), 6, true, 4));
	}

	@Test
	void leCouloirFrappeParLeHautEstUnPuitsDeDeuxDeLarge() {
		ShapePlanner.Hit top = new ShapePlanner.Hit(O, Direction.UP, Direction.EAST, 65, 6, true);
		assertEquals(List.of(O.east(), O.below(), O.below().east(), O.below(2), O.below(2).east()),
				ShapePlanner.plan(MiningShape.CORRIDOR, top, ALL, ALL));
	}

	@Test
	void unTunnelClairseméNeVaPasPlusLoinQueSonBudget() {
		// Seule la colonne du centre est minable : une couche = un bloc, mais pas plus de couches que
		// le budget n'en demande pour des couches pleines (8 pour 63 blocs).
		List<BlockPos> tunnel = ShapePlanner.plan(MiningShape.TUNNEL, hit(64), pos -> pos.getX() == 0 && pos.getY() == 64, ALL);
		assertEquals(7, tunnel.size());
		assertEquals(O.north(7), tunnel.getLast());
	}

	@Test
	void lesBordsDeLArbre() {
		BlockPos cut = new BlockPos(100, 70, -50);
		ShapePlanner.Hit hit = new ShapePlanner.Hit(cut, FACE, Direction.NORTH, 70, 1024, true);
		Set<BlockPos> logs = new HashSet<>();
		for (int i = 1; i <= 8; i++) {
			logs.add(cut.east(i));
			logs.add(cut.west(i));
			logs.add(cut.north(i));
			logs.add(cut.south(i));
		}
		logs.add(cut.below().east());
		List<BlockPos> tree = ShapePlanner.plan(MiningShape.TREE, hit, ALL, logs::contains);
		// Au niveau de la coupe : oui, dans les quatre directions jusqu'à 6 blocs ; au-delà ou dessous : non.
		for (Direction side : Direction.Plane.HORIZONTAL) {
			assertTrue(tree.contains(cut.relative(side, ShapePlanner.TREE_RADIUS)), side + " à 6 blocs");
			assertFalse(tree.contains(cut.relative(side, ShapePlanner.TREE_RADIUS + 1)), side + " à 7 blocs");
		}
		assertFalse(tree.contains(cut.below().east()));
		assertEquals(4 * ShapePlanner.TREE_RADIUS, tree.size());
	}

	@Test
	void unEscalierNAPasUneMarcheDeTrop() {
		// Monde minable sauf la colonne de départ : le budget n'est jamais atteint, le nombre de marches
		// reste celui que le budget demande (4 pour 11 blocs), pas une de plus.
		List<BlockPos> stairs = ShapePlanner.plan(MiningShape.STAIRS_DOWN, hit(12), pos -> !(pos.getX() == 0 && pos.getZ() == 0), ALL);
		assertEquals(9, stairs.size());
		assertTrue(stairs.stream().allMatch(pos -> pos.getZ() >= -3), "marche de trop : " + stairs);
	}

	@Test
	void unCarreNAQuUneCouche() {
		List<BlockPos> square = ShapePlanner.plan(MiningShape.SQUARE, hit(64), ALL, ALL);
		assertEquals(8, square.size());
		assertTrue(square.stream().allMatch(pos -> pos.getZ() == 0));
	}

	@Test
	void leCouloirSuitLaHauteurDuJoueur() {
		// Bloc à hauteur des yeux (pieds un bloc plus bas) : le couloir prend le bloc du dessous.
		ShapePlanner.Hit eyes = new ShapePlanner.Hit(O, FACE, Direction.NORTH, 63, 6, true);
		assertEquals(List.of(O.below(), O.north(), O.north().below(), O.north(2), O.north(2).below()),
				ShapePlanner.plan(MiningShape.CORRIDOR, eyes, ALL, ALL));
		// Bloc à hauteur des pieds : le couloir prend celui du dessus.
		ShapePlanner.Hit feet = new ShapePlanner.Hit(O, FACE, Direction.NORTH, 64, 2, true);
		assertEquals(List.of(O.above()), ShapePlanner.plan(MiningShape.CORRIDOR, feet, ALL, ALL));
	}

	@Test
	void lEscalierDescendDUnBlocParMarche() {
		List<BlockPos> stairs = ShapePlanner.plan(MiningShape.STAIRS_DOWN, hit(12), ALL, ALL);
		assertEquals(List.of(
				O.above(), O.above(2),
				O.north().below(), O.north(), O.north().above(),
				O.north(2).below(2), O.north(2).below(), O.north(2),
				O.north(3).below(3), O.north(3).below(2), O.north(3).below()), stairs);
	}

	@Test
	void lEscalierMonteDUnBlocParMarche() {
		List<BlockPos> stairs = ShapePlanner.plan(MiningShape.STAIRS_UP, hit(6), ALL, ALL);
		assertEquals(List.of(O.above(), O.above(2), O.north().above(), O.north().above(2), O.north().above(3)), stairs);
	}

	@Test
	void lArbreNeDescendPasEtResteAutourDuTronc() {
		Set<BlockPos> logs = new HashSet<>();
		for (int y = -3; y <= 8; y++) {
			logs.add(O.above(y));
		}
		for (int x = 1; x <= 10; x++) {
			logs.add(O.above(8).east(x));
		}
		List<BlockPos> tree = ShapePlanner.plan(MiningShape.TREE, hit(1024), ALL, logs::contains);
		assertTrue(tree.stream().allMatch(pos -> pos.getY() >= 64), "l'arbre ne doit pas creuser sous le bloc cassé");
		assertTrue(tree.contains(O.above(8).east(ShapePlanner.TREE_RADIUS)));
		assertFalse(tree.contains(O.above(8).east(ShapePlanner.TREE_RADIUS + 1)), "trop loin du tronc");
		assertEquals(8 + ShapePlanner.TREE_RADIUS, tree.size());
	}

	@Test
	void leFilonResteLaRechercheDeVeinSearch() {
		Set<BlockPos> ore = Set.of(O, O.east(), O.east().above());
		assertEquals(VeinSearch.find(O, 63, true, ore::contains), ShapePlanner.plan(MiningShape.VEIN, hit(64), ALL, ore::contains));
	}

	/** Toutes les formes, toutes les faces : jamais le bloc cassé, jamais deux fois le même, toujours minable. */
	@Test
	void reglesCommunesATouteslesFormes() {
		RandomShapes.forAll(800, 9, 500, pos -> false, (cells, salt) -> {
			Random random = new Random(salt);
			Set<BlockPos> world = new HashSet<>();
			for (BlockPos pos : cells) {
				world.add(pos.offset(-4, 60, -4));
			}
			Direction face = Direction.values()[random.nextInt(6)];
			Direction facing = Direction.from2DDataValue(random.nextInt(4));
			int max = 1 + random.nextInt(80);
			for (MiningShape shape : MiningShape.values()) {
				ShapePlanner.Hit hit = new ShapePlanner.Hit(O, face, facing, 63 + random.nextInt(3), max, random.nextBoolean());
				List<BlockPos> plan = ShapePlanner.plan(shape, hit, world::contains, world::contains);
				assertTrue(plan.size() <= max - 1, shape + " dépasse le maximum");
				assertEquals(plan.size(), new HashSet<>(plan).size(), shape + " : un bloc deux fois");
				assertFalse(plan.contains(O), shape + " : le bloc cassé est dans la liste");
				assertTrue(world.containsAll(plan), shape + " : un bloc non minable est dans la liste");
				// Un budget plus petit donne le début de la même liste.
				ShapePlanner.Hit smaller = new ShapePlanner.Hit(O, face, facing, hit.feetY(), Math.max(1, max / 2), hit.diagonals());
				List<BlockPos> cut = ShapePlanner.plan(shape, smaller, world::contains, world::contains);
				assertEquals(plan.subList(0, Math.min(cut.size(), plan.size())), cut, shape + " : la limite ne garde pas le début");
			}
		});
	}
}
