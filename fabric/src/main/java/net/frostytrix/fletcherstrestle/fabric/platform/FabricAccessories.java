package net.frostytrix.fletcherstrestle.fabric.platform;

import net.fabricmc.loader.api.FabricLoader;
import net.frostytrix.fletcherstrestle.fabric.compat.TrinketsCompat;
import net.frostytrix.fletcherstrestle.platform.AccessoriesPlatform;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** Trinkets, when it's installed. TrinketsCompat is only touched then, so the mod loads without it. */
public class FabricAccessories implements AccessoriesPlatform {
    private static final boolean TRINKETS = FabricLoader.getInstance().isModLoaded("trinkets");

    @Override
    public void forEachWorn(Player player, Predicate<ItemStack> filter, Worn found) {
        if (TRINKETS) {
            TrinketsCompat.forEachWorn(player, filter, found);
        }
    }

    @Override
    public void put(Player player, String slot, int index, ItemStack stack) {
        if (TRINKETS) {
            TrinketsCompat.put(player, slot, index, stack);
        }
    }
}
