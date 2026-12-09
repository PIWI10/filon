package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Applique les réglages au monde : quels blocs forment un filon avec le bloc de départ. */
public final class VeinFinder {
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
		if (config.requireCorrectTool && !player.hasCorrectToolForDrops(state)) {
			return false;
		}
		return config.minFood == 0 || player.getFoodData().getFoodLevel() > config.minFood;
	}

	/** Positions du filon, hors bloc de départ, dans la limite de {@code maxBlocks - 1} blocs. */
	public static List<BlockPos> find(Level level, BlockPos origin, BlockState originState, FilonConfig config, BlockFilter filter) {
		return VeinSearch.find(origin, config.maxBlocks - 1, config.diagonals, pos -> {
			if (!level.isLoaded(pos)) {
				return false;
			}
			BlockState state = level.getBlockState(pos);
			return sameKind(originState, state, config.oreVariants) && filter.allows(state) && state.getDestroySpeed(level, pos) >= 0;
		});
	}
}
