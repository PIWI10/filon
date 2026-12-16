package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le contour sur des formes dont on connaît la réponse à la main. */
class VeinOutlineTest {
	private static final BlockPos O = new BlockPos(10, 64, -3);

	@Test
	void unBlocSeulDonneLesDouzeAretesDuCube() {
		VeinOutline outline = VeinOutline.of(List.of(O));
		assertEquals(12, outline.edges().size());
		assertTrue(outline.edges().stream().allMatch(edge -> edge.length() == 1));
		assertEquals(6, outline.faces().size());
	}

	@Test
	void uneBarreDroiteFusionneSesAretesEnQuatreLongues() {
		List<BlockPos> bar = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			bar.add(O.east(i));
		}
		VeinOutline outline = VeinOutline.of(bar);
		// 4 longues arêtes le long de X, 4 courtes à chaque bout : 12 lignes au lieu de 5 × 12.
		Map<Integer, Long> byLength = outline.edges().stream().collect(Collectors.groupingBy(VeinOutline.Edge::length, Collectors.counting()));
		assertEquals(Map.of(5, 4L, 1, 8L), byLength);
		assertEquals(4 * 5 + 2, outline.faces().size());
	}

	@Test
	void unPaveNaQueSesDouzeAretesExterieures() {
		List<BlockPos> box = new ArrayList<>();
		for (int x = 0; x < 3; x++) {
			for (int y = 0; y < 4; y++) {
				for (int z = 0; z < 2; z++) {
					box.add(O.offset(x, y, z));
				}
			}
		}
		VeinOutline outline = VeinOutline.of(box);
		assertEquals(12, outline.edges().size());
		Map<Direction.Axis, List<Integer>> lengths = outline.edges().stream().collect(Collectors.groupingBy(VeinOutline.Edge::axis,
				Collectors.mapping(VeinOutline.Edge::length, Collectors.toList())));
		assertEquals(List.of(3, 3, 3, 3), lengths.get(Direction.Axis.X));
		assertEquals(List.of(4, 4, 4, 4), lengths.get(Direction.Axis.Y));
		assertEquals(List.of(2, 2, 2, 2), lengths.get(Direction.Axis.Z));
		assertEquals(2 * (3 * 4 + 4 * 2 + 2 * 3), outline.faces().size());
	}

	@Test
	void deuxBlocsQuiNeSeTouchentQueParUneAreteGardentCetteArete() {
		// Contact en diagonale (comme un filon de minerai) : l'arête commune est un pli des deux côtés.
		VeinOutline outline = VeinOutline.of(List.of(O, O.above().east()));
		// 23 segments unitaires (l'arête commune une seule fois), dont quatre paires alignées fusionnées.
		assertEquals(23 - 4, outline.edges().size());
		assertEquals(12, outline.faces().size());
	}

	@Test
	void unCoinRentrantGardeSonPli() {
		// Un L de trois blocs : l'arête intérieure du coin reste tracée (trois cellules pleines sur quatre).
		VeinOutline outline = VeinOutline.of(List.of(O, O.east(), O.above()));
		boolean inner = outline.edges().stream().anyMatch(edge -> edge.axis() == Direction.Axis.Z
				&& edge.x() == O.getX() + 1 && edge.y() == O.getY() + 1 && edge.z() == O.getZ());
		assertTrue(inner, "le pli intérieur du L manque : " + outline.edges());
	}

	@Test
	void unFilonVideNeDonneRien() {
		VeinOutline outline = VeinOutline.of(List.of());
		assertTrue(outline.edges().isEmpty());
		assertTrue(outline.faces().isEmpty());
	}
}
