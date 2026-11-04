package net.frostytrix.fletcherstrestle.neoforge.platform;

import net.frostytrix.fletcherstrestle.compat.curios.CuriosCompat;
import net.frostytrix.fletcherstrestle.platform.AccessoriesPlatform;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.function.Predicate;

/** Curios, when it's installed. CuriosCompat is only touched then, so the mod loads without it. */
public class NeoForgeAccessories implements AccessoriesPlatform {
    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    @Override
    public void forEachWorn(Player player, Predicate<ItemStack> filter, Worn found) {
        if (CURIOS) {
            CuriosCompat.forEachWorn(player, filter, found);
        }
    }

    @Override
    public void put(Player player, String slot, int index, ItemStack stack) {
        if (CURIOS) {
            CuriosCompat.put(player, slot, index, stack);
        }
    }
}
