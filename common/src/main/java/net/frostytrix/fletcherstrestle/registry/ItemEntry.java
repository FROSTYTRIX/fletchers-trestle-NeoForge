package net.frostytrix.fletcherstrestle.registry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** A registered item. It is an {@link ItemLike}, so it can go straight into recipes and stacks. */
public class ItemEntry<T extends Item> extends RegistryEntry<Item, T> implements ItemLike {
    protected ItemEntry(ResourceKey<Item> key) {
        super(key);
    }

    @Override
    public Item asItem() {
        return get();
    }

    public ItemStack toStack() {
        return new ItemStack(get());
    }
}
