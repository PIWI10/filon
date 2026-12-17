package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Les blocs que mine chaque forme, sans le monde : le monde n'entre que par deux prédicats. Toute la
 * géométrie (tunnel, escaliers, arbre…) se teste donc sur de simples ensembles de positions.
 */
public final class ShapePlanner {
	/** Rayon horizontal d'un arbre autour du bloc cassé (les grands chênes et les acacias tiennent dedans). */
	public static final int TREE_RADIUS = 6;

	/**
	 * Ce qu'il faut savoir du coup porté.
	 *
	 * @param face      la face du bloc cassé qui a été frappée (tournée vers le joueur)
	 * @param facing    la direction horizontale du regard du joueur (pour les escaliers)
	 * @param feetY     la hauteur des pieds du joueur (pour le couloir)
	 * @param max       nombre maximum de blocs, bloc cassé compris
	 * @param diagonals le filon et l'arbre suivent aussi les arêtes et les coins
	 */
	public record Hit(BlockPos origin, Direction face, Direction facing, int feetY, int max, boolean diagonals, int size) {
		/** Tunnel et carré de 3 × 3. */
		public Hit(BlockPos origin, Direction face, Direction facing, int feetY, int max, boolean diagonals) {
			this(origin, face, facing, feetY, max, diagonals, 3);
		}

		public Hit {
			if (size < 1 || size % 2 == 0) {
				throw new IllegalArgumentException("size must be odd and positive: " + size);
			}
			origin = origin.immutable();
			if (facing.getAxis() == Direction.Axis.Y) {
				throw new IllegalArgumentException("facing must be horizontal: " + facing);
			}
		}
	}

	private ShapePlanner() {
	}

	/**
	 * Les positions à miner après le bloc cassé (lui exclu), dans l'ordre où les miner.
	 *
	 * @param mineable une position que cette forme peut casser (ni air, ni liquide, ni bloc incassable…)
	 * @param sameKind une position du même bloc que celui cassé (pour le filon et l'arbre)
	 */
	public static List<BlockPos> plan(MiningShape shape, Hit hit, Predicate<BlockPos> mineable, Predicate<BlockPos> sameKind) {
		int budget = hit.max() - 1;
		if (budget <= 0) {
			return List.of();
		}
		Direction into = hit.face().getOpposite();
		return switch (shape) {
			case VEIN -> VeinSearch.find(hit.origin(), budget, hit.diagonals(), sameKind);
			case TREE -> tree(hit, budget, sameKind);
			case TUNNEL -> layers(hit.origin(), into, crossSection(into, hit.size() / 2), depthFor(budget, hit.size() * hit.size()), budget, mineable);
			case SQUARE -> layers(hit.origin(), into, crossSection(into, hit.size() / 2), 1, budget, mineable);
			case CORRIDOR -> layers(hit.origin(), into, corridor(hit, into), depthFor(budget, 2), budget, mineable);
			case STAIRS_DOWN -> stairs(hit, -1, budget, mineable);
			case STAIRS_UP -> stairs(hit, 1, budget, mineable);
		};
	}

	/** Assez de couches pour remplir le budget si elles sont pleines. */
	private static int depthFor(int budget, int perLayer) {
		return Math.max(1, (budget + perLayer) / perLayer);
	}

	/**
	 * Le motif d'une couche, perpendiculaire à {@code axis} : le centre d'abord, puis l'anneau autour
	 * (les blocs les plus utiles partent les premiers si le budget coupe la couche).
	 */
	static List<BlockPos> crossSection(Direction into, int radius) {
		Direction[] plane = perpendicular(into);
		List<BlockPos> cells = new ArrayList<>();
		cells.add(BlockPos.ZERO);
		for (int ring = 1; ring <= radius; ring++) {
			for (int a = -ring; a <= ring; a++) {
				for (int b = -ring; b <= ring; b++) {
					if (Math.max(Math.abs(a), Math.abs(b)) == ring) {
						cells.add(BlockPos.ZERO.relative(plane[0], a).relative(plane[1], b));
					}
				}
			}
		}
		return cells;
	}

	/** Couloir d'un bloc sur deux : le bloc cassé et celui au-dessus ou au-dessous, à hauteur du joueur. */
	private static List<BlockPos> corridor(Hit hit, Direction into) {
		if (into.getAxis() == Direction.Axis.Y) {
			// Vers le bas ou le haut : un puits de deux blocs de large dans le sens du regard.
			return List.of(BlockPos.ZERO, BlockPos.ZERO.relative(hit.facing()));
		}
		return List.of(BlockPos.ZERO, hit.origin().getY() > hit.feetY() ? BlockPos.ZERO.below() : BlockPos.ZERO.above());
	}

	/** Couches successives du motif, de plus en plus profondes dans la direction {@code into}. */
	private static List<BlockPos> layers(BlockPos origin, Direction into, List<BlockPos> pattern, int depth, int budget, Predicate<BlockPos> mineable) {
		List<BlockPos> found = new ArrayList<>();
		for (int k = 0; k < depth; k++) {
			BlockPos center = origin.relative(into, k);
			for (BlockPos offset : pattern) {
				BlockPos pos = center.offset(offset);
				if (pos.equals(origin) || !mineable.test(pos)) {
					continue;
				}
				found.add(pos);
				if (found.size() >= budget) {
					return found;
				}
			}
		}
		return found;
	}

	/**
	 * Escalier d'un bloc de large, trois de haut (la place de descendre ou de monter sans se cogner),
	 * qui avance dans le sens du regard et change d'un bloc de hauteur à chaque marche.
	 */
	private static List<BlockPos> stairs(Hit hit, int rise, int budget, Predicate<BlockPos> mineable) {
		List<BlockPos> found = new ArrayList<>();
		int steps = depthFor(budget, 3);
		for (int k = 0; k < steps; k++) {
			BlockPos bottom = hit.origin().relative(hit.facing(), k).above(rise * k);
			for (int dy = 0; dy <= 2; dy++) {
				BlockPos pos = bottom.above(dy);
				if (pos.equals(hit.origin()) || !mineable.test(pos)) {
					continue;
				}
				found.add(pos);
				if (found.size() >= budget) {
					return found;
				}
			}
		}
		return found;
	}

	/** Les bûches de l'arbre : comme un filon, mais pas sous le bloc cassé ni loin du tronc. */
	private static List<BlockPos> tree(Hit hit, int budget, Predicate<BlockPos> sameKind) {
		BlockPos origin = hit.origin();
		return VeinSearch.find(origin, budget, hit.diagonals(), pos -> pos.getY() >= origin.getY()
				&& Math.abs(pos.getX() - origin.getX()) <= TREE_RADIUS
				&& Math.abs(pos.getZ() - origin.getZ()) <= TREE_RADIUS
				&& sameKind.test(pos));
	}

	/** Les deux directions qui forment le plan perpendiculaire à {@code into}. */
	static Direction[] perpendicular(Direction into) {
		return switch (into.getAxis()) {
			case X -> new Direction[] {Direction.UP, Direction.SOUTH};
			case Y -> new Direction[] {Direction.EAST, Direction.SOUTH};
			case Z -> new Direction[] {Direction.UP, Direction.EAST};
		};
	}
}
