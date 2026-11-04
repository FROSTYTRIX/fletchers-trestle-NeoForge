package net.frostytrix.fletcherstrestle.platform;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** Items worn in an accessory mod's slots: Curios on NeoForge. Does nothing when no such mod is installed. */
public interface AccessoriesPlatform {
    /** Every worn stack that {@code filter} accepts, with the slot it's in. */
    void forEachWorn(Player player, Predicate<ItemStack> filter, Worn found);

    /** Puts a stack back in a worn slot, so the change is saved and synced. */
    void put(Player player, String slot, int index, ItemStack stack);

    @FunctionalInterface
    interface Worn {
        void accept(ItemStack stack, String slot, int index);
    }
}
