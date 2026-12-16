package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La recherche du filon sur des mondes tirés au hasard, comparée à un calcul indépendant des distances
 * (relaxation répétée jusqu'à point fixe, sans file d'attente).
 */
class VeinSearchProperties {
	private static final BlockPos ORIGIN = new BlockPos(3, 3, 3);

	private static final int TRIES = 1500;
	private static final int SIZE = 7;
	private static final int MAX_CELLS = 150;

	private static void forAll(java.util.function.BiConsumer<Set<BlockPos>, Long> property) {
		RandomShapes.forAll(TRIES, SIZE, MAX_CELLS, ORIGIN::equals, property);
	}

	/** Sans limite, le filon est exactement la composante connexe du bloc de départ. */
	@Test
	void trouveToutLeFilonEtRienQueLui() {
		forAll((ore, salt) -> {
			boolean diagonals = new Random(salt).nextBoolean();
			Map<BlockPos, Integer> distance = distances(ore, diagonals);
			List<BlockPos> vein = VeinSearch.find(ORIGIN, 10_000, diagonals, ore::contains);
			Set<BlockPos> expected = new HashSet<>(distance.keySet());
			expected.remove(ORIGIN);
			assertEquals(expected, new HashSet<>(vein));
			assertEquals(vein.size(), new HashSet<>(vein).size(), "un bloc apparaît deux fois");
			assertFalse(vein.contains(ORIGIN));
		});
	}

	/** Les blocs sortent du plus proche au plus loin (en nombre de pas dans le filon). */
	@Test
	void duPlusProcheAuPlusLoin() {
		forAll((ore, salt) -> {
			boolean diagonals = new Random(salt).nextBoolean();
			Map<BlockPos, Integer> distance = distances(ore, diagonals);
			List<BlockPos> vein = VeinSearch.find(ORIGIN, 10_000, diagonals, ore::contains);
			for (int i = 1; i < vein.size(); i++) {
				assertTrue(distance.get(vein.get(i - 1)) <= distance.get(vein.get(i)), "ordre cassé à " + vein.get(i));
			}
		});
	}

	/** Avec une limite, on obtient le début de la recherche sans limite. */
	@Test
	void laLimiteCoupeLaFinDeLaListe() {
		forAll((ore, salt) -> {
			Random random = new Random(salt);
			boolean diagonals = random.nextBoolean();
			int max = random.nextInt(0, 151);
			List<BlockPos> all = VeinSearch.find(ORIGIN, 10_000, diagonals, ore::contains);
			List<BlockPos> limited = VeinSearch.find(ORIGIN, max, diagonals, ore::contains);
			assertEquals(all.subList(0, Math.min(max, all.size())), limited);
		});
	}

	/** Sans les diagonales, le filon est inclus dans celui qui les suit. */
	@Test
	void lesFacesSeulesDonnentMoinsDeBlocs() {
		forAll((ore, salt) -> {
			Set<BlockPos> faces = new HashSet<>(VeinSearch.find(ORIGIN, 10_000, false, ore::contains));
			Set<BlockPos> all = new HashSet<>(VeinSearch.find(ORIGIN, 10_000, true, ore::contains));
			assertTrue(all.containsAll(faces));
		});
	}

	/** Distance de chaque bloc atteignable au départ, par relaxation jusqu'à ce que plus rien ne bouge. */
	private static Map<BlockPos, Integer> distances(Set<BlockPos> ore, boolean diagonals) {
		Map<BlockPos, Integer> distance = new HashMap<>();
		distance.put(ORIGIN, 0);
		boolean changed = true;
		while (changed) {
			changed = false;
			for (BlockPos pos : ore) {
				for (BlockPos other : ore) {
					Integer known = distance.get(other);
					if (known == null || !neighbours(pos, other, diagonals)) {
						continue;
					}
					Integer current = distance.get(pos);
					if (current == null || known + 1 < current) {
						distance.put(pos, known + 1);
						changed = true;
					}
				}
			}
		}
		return distance;
	}

	private static boolean neighbours(BlockPos a, BlockPos b, boolean diagonals) {
		int dx = Math.abs(a.getX() - b.getX());
		int dy = Math.abs(a.getY() - b.getY());
		int dz = Math.abs(a.getZ() - b.getZ());
		if (dx > 1 || dy > 1 || dz > 1 || dx + dy + dz == 0) {
			return false;
		}
		return diagonals || dx + dy + dz == 1;
	}
}
