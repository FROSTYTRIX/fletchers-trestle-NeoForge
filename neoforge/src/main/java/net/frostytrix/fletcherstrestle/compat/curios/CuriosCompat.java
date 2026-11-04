package net.frostytrix.fletcherstrestle.compat.curios;

import net.frostytrix.fletcherstrestle.platform.AccessoriesPlatform;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.function.Predicate;

/**
 * Items worn in Curios slots. Only {@code NeoForgeAccessories} calls in here, and
 * only when Curios is installed, so the mod loads without it. Which slot a
 * quiver fits is data: the {@code curios:back} item tag, and the back slot given
 * to players by {@code data/fletcherstrestle/curios/entities/quiver.json}.
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static void forEachWorn(Player player, Predicate<ItemStack> filter, AccessoriesPlatform.Worn found) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (SlotResult result : curios.findCurios(filter)) {
                found.accept(result.stack(), result.slotContext().identifier(), result.slotContext().index());
            }
        });
    }

    public static void put(Player player, String slot, int index, ItemStack stack) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> curios.setEquippedCurio(slot, index, stack));
    }
}
