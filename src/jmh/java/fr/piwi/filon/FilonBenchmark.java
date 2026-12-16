package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Ce que coûte Filon côté calcul, pour des filons de 64 à 1024 blocs : la recherche en largeur, le
 * contour et le plan d'un tunnel. Le monde est un ensemble de positions, comme dans les tests.
 */
@State(Scope.Benchmark)
public class FilonBenchmark {
	@Param({"64", "256", "1024"})
	public int size;

	private BlockPos origin;
	private Set<BlockPos> ore;
	private List<BlockPos> vein;

	@Setup
	public void setUp() {
		origin = new BlockPos(0, 0, 0);
		// Un filon tortueux : une marche au hasard qui fait grossir la composante jusqu'à « size » blocs.
		Random random = new Random(42);
		ore = new HashSet<>();
		ore.add(origin);
		BlockPos cursor = origin;
		while (ore.size() < size) {
			cursor = cursor.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
			ore.add(cursor);
		}
		vein = VeinSearch.find(origin, size, true, ore::contains);
	}

	@Benchmark
	public List<BlockPos> veinSearch() {
		return VeinSearch.find(origin, size, true, ore::contains);
	}

	@Benchmark
	public VeinOutline outline() {
		return VeinOutline.of(vein);
	}

	@Benchmark
	public List<BlockPos> tunnelPlan() {
		ShapePlanner.Hit hit = new ShapePlanner.Hit(origin, Direction.SOUTH, Direction.NORTH, 0, size, true);
		return ShapePlanner.plan(MiningShape.TUNNEL, hit, pos -> true, ore::contains);
	}
}
