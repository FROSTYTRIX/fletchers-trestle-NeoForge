package net.frostytrix.fletcherstrestle.compat.curios;

import net.frostytrix.fletcherstrestle.item.custom.CarriedQuiver;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;

/**
 * Quivers worn in Curios slots. Only {@link CarriedQuiver} calls in here, and
 * only when Curios is installed, so the mod loads without it. Which slot a
 * quiver fits is data: the {@code curios:back} item tag, and the back slot given
 * to players by {@code data/fletcherstrestle/curios/entities/quiver.json}.
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static void wornQuivers(Player player, List<CarriedQuiver> found) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (SlotResult result : curios.findCurios(stack -> stack.getItem() instanceof ModularQuiverItem)) {
                found.add(new CarriedQuiver(result.stack(), -1, result.slotContext().identifier(),
                        result.slotContext().index()));
            }
        });
    }

    public static void put(Player player, String slot, int index, ItemStack stack) {
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> curios.setEquippedCurio(slot, index, stack));
    }
}
