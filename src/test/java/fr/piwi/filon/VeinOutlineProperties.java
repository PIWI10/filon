package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Le contour sur des milliers de formes tirées au hasard (voir {@link RandomShapes}), comparé à une
 * version naïve qui teste chaque segment de la grille un par un. Une propriété fausse est affichée avec
 * le plus petit contre-exemple trouvé.
 */
class VeinOutlineProperties {
	private static final int TRIES = 3000;
	private static final int SIZE = 6;
	private static final int MAX_CELLS = 80;

	/** Le résultat, segment unitaire par segment unitaire, est exactement celui de la version naïve. */
	@Test
	void memesAretesQueLaVersionNaive() {
		RandomShapes.forAll(TRIES, SIZE, MAX_CELLS, pos -> false, (cells, salt) ->
				assertEquals(naiveSegments(cells), unitSegments(VeinOutline.of(cells))));
	}

	/** Chaque face cachée par un voisin du filon disparaît : 6 par bloc, moins 2 par paire de voisins. */
	@Test
	void facesExterieures() {
		RandomShapes.forAll(TRIES, SIZE, MAX_CELLS, pos -> false, (cells, salt) -> {
			int touching = 0;
			for (BlockPos pos : cells) {
				for (Direction side : List.of(Direction.EAST, Direction.UP, Direction.SOUTH)) {
					if (cells.contains(pos.relative(side))) {
						touching++;
					}
				}
			}
			assertEquals(6 * cells.size() - 2 * touching, VeinOutline.of(cells).faces().size());
			// Et chaque face annoncée donne bien sur une case vide, du bon côté.
			for (VeinOutline.Face face : VeinOutline.of(cells).faces()) {
				assertTrue(cells.contains(face.pos()));
				assertFalse(cells.contains(face.pos().relative(face.side())), "face " + face + " collée à un bloc du filon");
			}
		});
	}

	/** Les segments fusionnés ne se chevauchent pas et sont aussi longs que possible. */
	@Test
	void aretesDisjointesEtMaximales() {
		RandomShapes.forAll(TRIES, SIZE, MAX_CELLS, pos -> false, (cells, salt) -> {
			List<VeinOutline.Edge> edges = VeinOutline.of(cells).edges();
			Set<List<Integer>> starts = new HashSet<>();
			Set<List<Integer>> ends = new HashSet<>();
			int units = 0;
			for (VeinOutline.Edge edge : edges) {
				assertTrue(edge.length() >= 1);
				units += edge.length();
				starts.add(List.of(edge.axis().ordinal(), edge.x(), edge.y(), edge.z()));
				ends.add(List.of(edge.axis().ordinal(), edge.endX(), edge.endY(), edge.endZ()));
			}
			assertEquals(units, unitSegments(VeinOutline.of(cells)).size(), "deux arêtes se chevauchent");
			for (List<Integer> end : ends) {
				assertFalse(starts.contains(end), "deux arêtes bout à bout auraient dû être fusionnées : " + end);
			}
		});
	}

	/** Déplacer le filon déplace son contour, sans rien changer d'autre. */
	@Test
	void invariantParTranslation() {
		RandomShapes.forAll(1000, SIZE, MAX_CELLS, pos -> false, (cells, salt) -> {
			Random random = new Random(salt);
			int dx = random.nextInt(-30_000_000, 30_000_000);
			int dy = random.nextInt(-64, 300);
			int dz = random.nextInt(-30_000_000, 30_000_000);
			Set<BlockPos> moved = new HashSet<>();
			for (BlockPos pos : cells) {
				moved.add(pos.offset(dx, dy, dz));
			}
			Set<List<Integer>> expected = new HashSet<>();
			for (List<Integer> segment : unitSegments(VeinOutline.of(cells))) {
				expected.add(List.of(segment.get(0), segment.get(1) + dx, segment.get(2) + dy, segment.get(3) + dz));
			}
			assertEquals(expected, unitSegments(VeinOutline.of(moved)));
		});
	}

	// ------------------------------------------------------------------ version naïve

	/** Tous les segments unitaires de la boîte englobante, testés un par un avec la règle du pli. */
	private static Set<List<Integer>> naiveSegments(Set<BlockPos> cells) {
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (BlockPos pos : cells) {
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
		}
		Set<List<Integer>> segments = new HashSet<>();
		for (int x = minX - 1; x <= maxX + 1; x++) {
			for (int y = minY - 1; y <= maxY + 1; y++) {
				for (int z = minZ - 1; z <= maxZ + 1; z++) {
					for (Direction.Axis axis : Direction.Axis.values()) {
						if (naiveCrease(cells, axis, x, y, z)) {
							segments.add(List.of(axis.ordinal(), x, y, z));
						}
					}
				}
			}
		}
		return segments;
	}

	/** La règle du pli écrite autrement : on regarde la forme des quatre cellules, pas leur nombre. */
	private static boolean naiveCrease(Set<BlockPos> cells, Direction.Axis axis, int x, int y, int z) {
		boolean[] filled = new boolean[4];
		int i = 0;
		for (int du = -1; du <= 0; du++) {
			for (int dv = -1; dv <= 0; dv++) {
				BlockPos cell = switch (axis) {
					case X -> new BlockPos(x, y + du, z + dv);
					case Y -> new BlockPos(x + du, y, z + dv);
					case Z -> new BlockPos(x + du, y + dv, z);
				};
				filled[i++] = cells.contains(cell);
			}
		}
		// filled : [(-1,-1), (-1,0), (0,-1), (0,0)]. Pas de pli : tout vide, tout plein, ou une moitié pleine.
		boolean allSame = filled[0] == filled[1] && filled[1] == filled[2] && filled[2] == filled[3];
		boolean halfU = filled[0] == filled[1] && filled[2] == filled[3] && filled[0] != filled[2];
		boolean halfV = filled[0] == filled[2] && filled[1] == filled[3] && filled[0] != filled[1];
		return !allSame && !halfU && !halfV;
	}

	private static Set<List<Integer>> unitSegments(VeinOutline outline) {
		Set<List<Integer>> segments = new HashSet<>();
		for (VeinOutline.Edge edge : outline.edges()) {
			for (int i = 0; i < edge.length(); i++) {
				int x = edge.x() + (edge.axis() == Direction.Axis.X ? i : 0);
				int y = edge.y() + (edge.axis() == Direction.Axis.Y ? i : 0);
				int z = edge.z() + (edge.axis() == Direction.Axis.Z ? i : 0);
				segments.add(List.of(edge.axis().ordinal(), x, y, z));
			}
		}
		return segments;
	}
}
