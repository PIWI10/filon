package fr.piwi.filon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * La file des blocs à miner, sans le monde : chaque position garde le bloc qu'on s'attend à y trouver.
 * Le monde n'entre que par des prédicats (« le bloc est-il encore là ? », « à portée ? », « à sauter ? »),
 * donc tout se teste sur de simples tables (voir MiningQueueTest).
 */
public final class MiningQueue {
	/** Position → bloc attendu, dans l'ordre d'arrivée. */
	private final Map<BlockPos, Block> blocks = new LinkedHashMap<>();

	public int size() {
		return blocks.size();
	}

	public boolean isEmpty() {
		return blocks.isEmpty();
	}

	public boolean contains(BlockPos pos) {
		return blocks.containsKey(pos);
	}

	public Collection<BlockPos> positions() {
		return blocks.keySet();
	}

	public Block expected(BlockPos pos) {
		return blocks.get(pos);
	}

	public void clear() {
		blocks.clear();
	}

	/** Ajoute une position (sauf si elle y est déjà). Renvoie true si elle est nouvelle. */
	public boolean add(BlockPos pos, Block expected) {
		return blocks.putIfAbsent(pos.immutable(), expected) == null;
	}

	/** Remet une position (bloc repris après une pause, ou retombé dans un trou déjà creusé). */
	public void put(BlockPos pos, Block expected) {
		blocks.put(pos.immutable(), expected);
	}

	public Block remove(BlockPos pos) {
		return blocks.remove(pos);
	}

	/** Retire les positions dont le bloc n'est plus celui attendu (cassé, par Filon ou par n'importe qui). */
	public int dropGone(BiPredicate<BlockPos, Block> stillThere) {
		int before = blocks.size();
		blocks.entrySet().removeIf(entry -> !stillThere.test(entry.getKey(), entry.getValue()));
		return before - blocks.size();
	}

	/**
	 * La position de la file la plus proche de {@code eye} qui est à portée et qu'on n'a pas à sauter,
	 * null s'il n'y en a pas.
	 */
	public BlockPos nearest(Vec3 eye, Predicate<BlockPos> inReach, Predicate<BlockPos> skip) {
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : blocks.keySet()) {
			if (!inReach.test(pos) || skip.test(pos)) {
				continue;
			}
			double distance = Vec3.atCenterOf(pos).distanceToSqr(eye);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = pos;
			}
		}
		return best;
	}

	/** La position la plus proche de {@code eye}, à portée ou non (pour montrer où aller). */
	public BlockPos nearestAnywhere(Vec3 eye) {
		return nearest(eye, pos -> true, pos -> false);
	}

	/**
	 * Retire {@code pos} et, si {@code connected}, les positions de la file du même bloc attendu qui
	 * la touchent de proche en proche (faces, arêtes, coins). Renvoie le nombre de positions retirées.
	 */
	public int removeGroup(BlockPos pos, boolean connected) {
		Block kind = blocks.get(pos);
		if (kind == null) {
			return 0;
		}
		if (!connected) {
			blocks.remove(pos);
			return 1;
		}
		Set<BlockPos> group = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		group.add(pos.immutable());
		queue.add(pos.immutable());
		while (!queue.isEmpty()) {
			BlockPos current = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						BlockPos next = current.offset(dx, dy, dz);
						if (blocks.get(next) == kind && group.add(next)) {
							queue.add(next);
						}
					}
				}
			}
		}
		group.forEach(blocks::remove);
		return group.size();
	}
}
