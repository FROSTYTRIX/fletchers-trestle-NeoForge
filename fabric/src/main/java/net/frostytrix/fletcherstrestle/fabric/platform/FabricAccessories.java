package net.frostytrix.fletcherstrestle.fabric.platform;

import net.frostytrix.fletcherstrestle.platform.AccessoriesPlatform;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** No accessory slots on Fabric yet: everything is carried in the inventory. */
public class FabricAccessories implements AccessoriesPlatform {
    @Override
    public void forEachWorn(Player player, Predicate<ItemStack> filter, Worn found) {
    }

    @Override
    public void put(Player player, String slot, int index, ItemStack stack) {
    }
}
