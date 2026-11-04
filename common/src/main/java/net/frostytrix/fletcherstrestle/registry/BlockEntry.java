package net.frostytrix.fletcherstrestle.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** A registered block. As an {@link ItemLike} it stands for its block item. */
public class BlockEntry<T extends Block> extends RegistryEntry<Block, T> implements ItemLike {
    protected BlockEntry(ResourceKey<Block> key) {
        super(key);
    }

    @Override
    public Item asItem() {
        return get().asItem();
    }
}
