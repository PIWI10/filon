package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Applique les réglages au monde : quels blocs partent avec le bloc de départ. */
public final class VeinFinder {
	/** Rayon horizontal d'une récolte autour de la plante cliquée. */
	public static final int HARVEST_RADIUS = 8;

	private VeinFinder() {
	}

	public static boolean sameKind(BlockState origin, BlockState other, boolean oreVariants) {
		if (other.isAir()) {
			return false;
		}
		if (other.getBlock() == origin.getBlock()) {
			return true;
		}
		return oreVariants && VeinSearch.sameOre(origin.getBlock().getDescriptionId(), other.getBlock().getDescriptionId());
	}

	/** Casser ce bloc avec ce qu'on a en main peut-il lancer un filon ? */
	public static boolean canStart(Player player, BlockState state, FilonConfig config, BlockFilter filter) {
		if (state.isAir() || !filter.allows(state)) {
			return false;
		}
		if (config.requireCorrectTool && !canDrop(player, state, config)) {
			return false;
		}
		return config.minFood == 0 || player.getFoodData().getFoodLevel() > config.minFood;
	}

	/**
	 * Un bloc qu'une forme géométrique (tunnel, escalier…) peut casser : ni air ni liquide, pas un bloc
	 * incassable, pas un coffre ni un autre bloc qui contient quelque chose, permis par la liste, et qui
	 * tombe avec l'outil en main si le réglage le demande.
	 */
	public static boolean mineable(Level level, Player player, BlockPos pos, FilonConfig config, BlockFilter filter) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.liquid() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0 || !filter.allows(state)) {
			return false;
		}
		if (config.protectFluids && holdsFluid(level, pos)) {
			return false;
		}
		return !config.requireCorrectTool || canDrop(player, state, config);
	}

	/**
	 * Casser ce bloc ouvrirait-il un passage à un liquide ? Oui s'il est lui-même gorgé d'eau, ou si de
	 * la lave ou de l'eau le touche sur un côté ou par-dessus (par-dessous, elle ne monte pas).
	 */
	public static boolean holdsFluid(Level level, BlockPos pos) {
		if (!level.getFluidState(pos).isEmpty()) {
			return true;
		}
		for (Direction side : FLUID_SIDES) {
			BlockPos next = pos.relative(side);
			if (level.isLoaded(next) && !level.getFluidState(next).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static final Direction[] FLUID_SIDES = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};

	/**
	 * L'outil en main fait-il tomber ce bloc ? Avec le choix automatique de l'outil, n'importe quel outil
	 * de la barre compte, puisque Filon le prendra.
	 */
	public static boolean canDrop(Player player, BlockState state, FilonConfig config) {
		if (player.hasCorrectToolForDrops(state)) {
			return true;
		}
		if (config.autoTool) {
			for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
				if (player.getInventory().getItem(slot).isCorrectToolForDrops(state)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Positions du filon, hors bloc de départ, dans la limite de {@code maxBlocks - 1} blocs. */
	public static List<BlockPos> find(Level level, BlockPos origin, BlockState originState, FilonConfig config, BlockFilter filter) {
		return VeinSearch.find(origin, config.maxBlocks - 1, config.diagonals, pos -> sameKindAt(level, pos, originState, config, filter));
	}

	/** Ce que mine la forme des réglages quand on casse {@code origin} par sa face {@code face}, bloc de départ exclu. */
	public static List<BlockPos> plan(Level level, Player player, BlockPos origin, BlockState originState, Direction face, FilonConfig config, BlockFilter filter) {
		ShapePlanner.Hit hit = new ShapePlanner.Hit(origin, face, player.getDirection(), player.blockPosition().getY(), config.maxBlocks, config.diagonals, config.size);
		return ShapePlanner.plan(config.shape, hit,
				pos -> mineable(level, player, pos, config, filter),
				pos -> sameKindAt(level, pos, originState, config, filter));
	}

	private static boolean sameKindAt(Level level, BlockPos pos, BlockState originState, FilonConfig config, BlockFilter filter) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return sameKind(originState, state, config.oreVariants) && filter.allows(state) && state.getDestroySpeed(level, pos) >= 0
				&& !(config.protectFluids && holdsFluid(level, pos));
	}

	// ------------------------------------------------------------------ récolte

	/** Une plante qu'on peut récolter : blé, carottes, pommes de terre, betteraves, verrues du Nether… à maturité. */
	public static boolean matureCrop(BlockState state) {
		if (state.getBlock() instanceof CropBlock crop) {
			return crop.isMaxAge(state);
		}
		if (state.getBlock() instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
		}
		return false;
	}

	/**
	 * Le champ autour de la plante cliquée, elle comprise : les plantes mûres de la même espèce reliées à
	 * elle. Le chemin passe aussi par les plantes pas encore mûres, qui restent en place.
	 */
	public static List<BlockPos> planHarvest(Level level, BlockPos origin, BlockState originState, FilonConfig config) {
		List<BlockPos> field = new ArrayList<>();
		field.add(origin.immutable());
		for (BlockPos pos : VeinSearch.find(origin, Integer.MAX_VALUE, true, pos -> level.isLoaded(pos)
				&& Math.abs(pos.getX() - origin.getX()) <= HARVEST_RADIUS && Math.abs(pos.getZ() - origin.getZ()) <= HARVEST_RADIUS
				&& Math.abs(pos.getY() - origin.getY()) <= 1 && level.getBlockState(pos).getBlock() == originState.getBlock())) {
			if (field.size() >= config.maxBlocks) {
				break;
			}
			if (matureCrop(level.getBlockState(pos))) {
				field.add(pos);
			}
		}
		return field;
	}
}
