package net.frostytrix.fletcherstrestle.fabric.compat;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import net.frostytrix.fletcherstrestle.platform.AccessoriesPlatform;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Items worn in Trinkets slots, Fabric's Curios. Only {@code FabricAccessories} calls in here, and
 * only when Trinkets is installed. Which slot a quiver fits is data: the {@code trinkets:chest/back}
 * item tag, and the slot given to players by {@code data/trinkets/entities/fletcherstrestle.json}.
 */
public final class TrinketsCompat {
    private TrinketsCompat() {
    }

    public static void forEachWorn(Player player, Predicate<ItemStack> filter, AccessoriesPlatform.Worn found) {
        TrinketsApi.getTrinketComponent(player).ifPresent(trinkets -> {
            for (Tuple<SlotReference, ItemStack> worn : trinkets.getEquipped(filter)) {
                SlotReference slot = worn.getA();
                found.accept(worn.getB(), slot.inventory().getSlotType().getId(), slot.index());
            }
        });
    }

    public static void put(Player player, String slot, int index, ItemStack stack) {
        TrinketsApi.getTrinketComponent(player).ifPresent(trinkets -> {
            int split = slot.indexOf('/');
            Map<String, TrinketInventory> group = trinkets.getInventory().get(slot.substring(0, split));
            TrinketInventory inventory = group == null ? null : group.get(slot.substring(split + 1));
            if (inventory != null && index < inventory.getContainerSize()) {
                inventory.setItem(index, stack);
            }
        });
    }
}
