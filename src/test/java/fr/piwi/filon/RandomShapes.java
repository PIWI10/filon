package fr.piwi.filon;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Tests par propriétés sans bibliothèque : on tire des milliers de formes au hasard avec une graine fixe
 * (même suite de cas à chaque lancement, donc un échec se rejoue à l'identique), et quand une propriété
 * échoue, on réduit la forme bloc par bloc jusqu'au plus petit contre-exemple avant de l'afficher.
 */
final class RandomShapes {
	/** Graine commune ; FILON_SEED=... pour explorer d'autres cas en local. */
	static final long SEED = Long.parseLong(System.getenv().getOrDefault("FILON_SEED", "20261216"));

	private RandomShapes() {
	}

	/** Jusqu'à {@code maxCells} positions dans un cube de côté {@code size} à partir de (0, 0, 0). */
	static Set<BlockPos> shape(Random random, int size, int maxCells) {
		Set<BlockPos> cells = new HashSet<>();
		int wanted = 1 + random.nextInt(maxCells);
		// Densité variable : des formes éparses (filons en diagonale) comme des blocs pleins.
		for (int i = 0; i < wanted; i++) {
			cells.add(new BlockPos(random.nextInt(size), random.nextInt(size), random.nextInt(size)));
		}
		return cells;
	}

	/**
	 * Vérifie {@code property} sur {@code tries} formes. Le second argument de la propriété est une graine
	 * propre au cas, pour tirer d'autres paramètres (réglages, limite…) de façon reproductible.
	 *
	 * @param keep positions qu'on ne retire jamais en réduisant (le bloc de départ, par exemple)
	 */
	static void forAll(int tries, int size, int maxCells, Predicate<BlockPos> keep, BiConsumer<Set<BlockPos>, Long> property) {
		Random random = new Random(SEED);
		for (int i = 0; i < tries; i++) {
			Set<BlockPos> cells = shape(random, size, maxCells);
			long salt = random.nextLong();
			Set<BlockPos> withKept = new HashSet<>(cells);
			addKept(withKept, size, keep);
			AssertionError failure = check(property, withKept, salt);
			if (failure != null) {
				Set<BlockPos> smallest = shrink(property, withKept, salt, keep);
				AssertionError reduced = check(property, smallest, salt);
				throw new AssertionError("propriété fausse au cas n° " + i + " (graine " + SEED + ", sel " + salt + ")\n"
						+ "plus petit contre-exemple (" + smallest.size() + " blocs) : " + sorted(smallest) + "\n"
						+ (reduced == null ? failure : reduced).getMessage(), failure);
			}
		}
	}

	private static void addKept(Set<BlockPos> cells, int size, Predicate<BlockPos> keep) {
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				for (int z = 0; z < size; z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (keep.test(pos)) {
						cells.add(pos);
					}
				}
			}
		}
	}

	/** Retire des blocs tant que la propriété reste fausse. */
	private static Set<BlockPos> shrink(BiConsumer<Set<BlockPos>, Long> property, Set<BlockPos> failing, long salt, Predicate<BlockPos> keep) {
		Set<BlockPos> current = new HashSet<>(failing);
		boolean progress = true;
		while (progress) {
			progress = false;
			for (BlockPos pos : sorted(current)) {
				if (keep.test(pos)) {
					continue;
				}
				Set<BlockPos> smaller = new HashSet<>(current);
				smaller.remove(pos);
				if (check(property, smaller, salt) != null) {
					current = smaller;
					progress = true;
				}
			}
		}
		return current;
	}

	private static AssertionError check(BiConsumer<Set<BlockPos>, Long> property, Set<BlockPos> cells, long salt) {
		try {
			property.accept(Set.copyOf(cells), salt);
			return null;
		} catch (AssertionError e) {
			return e;
		}
	}

	private static List<BlockPos> sorted(Set<BlockPos> cells) {
		List<BlockPos> list = new ArrayList<>(cells);
		list.sort(BlockPos::compareTo);
		return list;
	}
}
