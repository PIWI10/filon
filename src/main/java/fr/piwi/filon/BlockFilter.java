package fr.piwi.filon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** La liste de blocs des réglages, prête à être consultée : identifiants et tags. */
public final class BlockFilter {
	private final FilonConfig.ListMode mode;
	private final Set<Identifier> ids = new HashSet<>();
	private final List<TagKey<Block>> tags = new ArrayList<>();

	public BlockFilter(FilonConfig config) {
		mode = config.listMode;
		for (String raw : config.blocks) {
			BlockEntry entry = BlockEntry.parse(raw);
			if (entry == null) {
				continue;
			}
			Identifier id = Identifier.fromNamespaceAndPath(entry.namespace(), entry.path());
			if (entry.tag()) {
				tags.add(TagKey.create(Registries.BLOCK, id));
			} else {
				ids.add(id);
			}
		}
	}

	/** Ce bloc peut-il faire partie d'un filon ? */
	public boolean allows(BlockState state) {
		if (mode == FilonConfig.ListMode.OFF) {
			return true;
		}
		return (mode == FilonConfig.ListMode.ALLOW) == listed(state);
	}

	private boolean listed(BlockState state) {
		if (ids.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
			return true;
		}
		for (TagKey<Block> tag : tags) {
			if (state.is(tag)) {
				return true;
			}
		}
		return false;
	}
}
