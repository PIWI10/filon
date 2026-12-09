package fr.piwi.filon;

import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * La recherche du filon, sans le monde : un parcours en largeur à partir du bloc de départ.
 * Le monde n'apparaît que dans le prédicat, donc ça se teste avec de simples ensembles de positions.
 */
public final class VeinSearch {
	private VeinSearch() {
	}

	/**
	 * Positions reliées à {@code origin} qui satisfont {@code matches}, dans l'ordre de découverte
	 * (les plus proches du départ d'abord), bloc de départ exclu, dans la limite de {@code max}.
	 *
	 * @param diagonals true : les 26 voisins (faces, arêtes, coins, comme FTB Ultimine) ; false : les 6 faces
	 */
	public static List<BlockPos> find(BlockPos origin, int max, boolean diagonals, Predicate<BlockPos> matches) {
		List<BlockPos> found = new ArrayList<>();
		if (max <= 0) {
			return found;
		}
		Set<BlockPos> visited = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		visited.add(origin);
		queue.add(origin);
		while (!queue.isEmpty()) {
			BlockPos current = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						int moved = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
						if (moved == 0 || (!diagonals && moved != 1)) {
							continue;
						}
						BlockPos next = current.offset(dx, dy, dz);
						if (!visited.add(next) || !matches.test(next)) {
							continue;
						}
						found.add(next);
						if (found.size() >= max) {
							return found;
						}
						queue.add(next);
					}
				}
			}
		}
		return found;
	}

	/**
	 * Un minerai et sa variante deepslate (block.minecraft.deepslate_iron_ore ↔ block.minecraft.iron_ore)
	 * comptent comme le même filon. Marche aussi pour les minerais moddés qui suivent ce nommage.
	 */
	public static boolean sameOre(String descriptionId, String otherDescriptionId) {
		return descriptionId.endsWith("_ore") && otherDescriptionId.endsWith("_ore")
				&& descriptionId.replace("deepslate_", "").equals(otherDescriptionId.replace("deepslate_", ""));
	}
}
