package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Le contour d'un filon : les arêtes à tracer et les faces à teinter pour qu'un groupe de blocs se lise
 * comme un seul volume, sans le quadrillage de chaque bloc. Que de la géométrie sur des positions
 * entières, sans monde ni rendu : ça se teste seul (voir VeinOutlineTest et VeinOutlineProperties).
 *
 * <p>Une arête de la grille est partagée par quatre cellules. On la trace quand elle est un vrai pli
 * du volume : une ou trois cellules pleines sur les quatre, ou deux pleines en diagonale. Deux cellules
 * pleines côte à côte forment une surface plate (pas de pli), quatre pleines sont à l'intérieur.
 */
public final class VeinOutline {
	/** Un segment de la grille qui part de (x, y, z) et avance de {@code length} sur son axe. */
	public record Edge(Direction.Axis axis, int x, int y, int z, int length) {
		public int endX() {
			return x + (axis == Direction.Axis.X ? length : 0);
		}

		public int endY() {
			return y + (axis == Direction.Axis.Y ? length : 0);
		}

		public int endZ() {
			return z + (axis == Direction.Axis.Z ? length : 0);
		}
	}

	/** Une face de bloc du filon qui donne sur un bloc hors du filon. */
	public record Face(BlockPos pos, Direction side) {
	}

	private final List<Edge> edges;
	private final List<Face> faces;

	private VeinOutline(List<Edge> edges, List<Face> faces) {
		this.edges = edges;
		this.faces = faces;
	}

	/** Arêtes du contour, les segments alignés fusionnés en un seul (moins de lignes à tracer). */
	public List<Edge> edges() {
		return edges;
	}

	/** Faces extérieures du volume. */
	public List<Face> faces() {
		return faces;
	}

	public static VeinOutline of(Collection<BlockPos> cells) {
		// Les positions sont codées dans un long (BlockPos.asLong) : pas d'objet par case visitée,
		// des ensembles de primitives (fastutil, livré avec le jeu).
		LongOpenHashSet filled = new LongOpenHashSet(cells.size() * 2);
		for (BlockPos pos : cells) {
			filled.add(pos.asLong());
		}

		List<Face> faces = new ArrayList<>();
		Direction[] sides = Direction.values();
		Direction.Axis[] axes = Direction.Axis.values();
		// Arêtes unitaires déjà examinées, une table par axe.
		LongOpenHashSet[] seen = {new LongOpenHashSet(), new LongOpenHashSet(), new LongOpenHashSet()};
		// Arêtes unitaires du contour, regroupées par droite de la grille.
		Map<Line, IntArrayList> lines = new HashMap<>();
		LongIterator iterator = filled.iterator();
		while (iterator.hasNext()) {
			long packed = iterator.nextLong();
			int px = BlockPos.getX(packed);
			int py = BlockPos.getY(packed);
			int pz = BlockPos.getZ(packed);
			for (Direction side : sides) {
				if (!filled.contains(BlockPos.asLong(px + side.getStepX(), py + side.getStepY(), pz + side.getStepZ()))) {
					faces.add(new Face(new BlockPos(px, py, pz), side));
				}
			}
			// Les 12 arêtes du cube, chacune repérée par son extrémité la plus basse et son axe.
			for (Direction.Axis axis : axes) {
				for (int a = 0; a <= 1; a++) {
					for (int b = 0; b <= 1; b++) {
						int x = px;
						int y = py;
						int z = pz;
						switch (axis) {
							case X -> { y += a; z += b; }
							case Y -> { x += a; z += b; }
							case Z -> { x += a; y += b; }
						}
						if (!seen[axis.ordinal()].add(BlockPos.asLong(x, y, z)) || !crease(filled, axis, x, y, z)) {
							continue;
						}
						Line line = switch (axis) {
							case X -> new Line(axis, y, z);
							case Y -> new Line(axis, x, z);
							case Z -> new Line(axis, x, y);
						};
						lines.computeIfAbsent(line, l -> new IntArrayList()).add(switch (axis) {
							case X -> x;
							case Y -> y;
							case Z -> z;
						});
					}
				}
			}
		}

		List<Edge> edges = new ArrayList<>();
		for (Map.Entry<Line, IntArrayList> entry : lines.entrySet()) {
			Line line = entry.getKey();
			int[] starts = entry.getValue().toIntArray();
			Arrays.sort(starts);
			int runStart = starts[0];
			int previous = runStart;
			for (int i = 1; i <= starts.length; i++) {
				if (i < starts.length && starts[i] == previous + 1) {
					previous = starts[i];
					continue;
				}
				edges.add(line.edge(runStart, previous - runStart + 1));
				if (i < starts.length) {
					runStart = starts[i];
					previous = runStart;
				}
			}
		}
		edges.sort(Comparator.comparing(Edge::axis).thenComparingInt(Edge::x).thenComparingInt(Edge::y).thenComparingInt(Edge::z));
		return new VeinOutline(List.copyOf(edges), List.copyOf(faces));
	}

	/** Les quatre cellules autour de l'arête unitaire qui part de (x, y, z) en font-elles un pli ? */
	static boolean crease(LongOpenHashSet filled, Direction.Axis axis, int x, int y, int z) {
		// u et v : les deux autres axes. Les cellules sont en (u-1 | u) × (v-1 | v).
		boolean a = filled.contains(cell(axis, x, y, z, 0, 0));
		boolean b = filled.contains(cell(axis, x, y, z, -1, 0));
		boolean c = filled.contains(cell(axis, x, y, z, 0, -1));
		boolean d = filled.contains(cell(axis, x, y, z, -1, -1));
		int count = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0) + (d ? 1 : 0);
		return switch (count) {
			case 1, 3 -> true;
			case 2 -> (a && d) || (b && c);
			default -> false;
		};
	}

	private static long cell(Direction.Axis axis, int x, int y, int z, int du, int dv) {
		return switch (axis) {
			case X -> BlockPos.asLong(x, y + du, z + dv);
			case Y -> BlockPos.asLong(x + du, y, z + dv);
			case Z -> BlockPos.asLong(x + du, y + dv, z);
		};
	}

	/** Une droite de la grille parallèle à un axe, repérée par ses deux autres coordonnées. */
	private record Line(Direction.Axis axis, int u, int v) {
		Edge edge(int start, int length) {
			return switch (axis) {
				case X -> new Edge(axis, start, u, v, length);
				case Y -> new Edge(axis, u, start, v, length);
				case Z -> new Edge(axis, u, v, start, length);
			};
		}
	}
}
