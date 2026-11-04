package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A quiver a player carries, and where: a slot of their inventory, or worn in a
 * Curios slot ({@code wornSlot}, {@code wornIndex}) when Curios is installed.
 * {@link #all} lists them the way a bow looks for arrows: the worn one first,
 * then the inventory's in slot order.
 */
public record CarriedQuiver(ItemStack stack, int inventorySlot, String wornSlot, int wornIndex) {

    public static List<CarriedQuiver> all(Player player) {
        List<CarriedQuiver> found = new ArrayList<>();
        Services.ACCESSORIES.forEachWorn(player, stack -> stack.getItem() instanceof ModularQuiverItem,
                (stack, slot, index) -> found.add(new CarriedQuiver(stack, -1, slot, index)));
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof ModularQuiverItem) {
                found.add(new CarriedQuiver(stack, i, "", -1));
            }
        }
        return found;
    }

    /** The quiver a player reaches for first, or null if they carry none. */
    @Nullable
    public static CarriedQuiver first(Player player) {
        List<CarriedQuiver> all = all(player);
        return all.isEmpty() ? null : all.get(0);
    }

    public boolean worn() {
        return inventorySlot < 0;
    }

    /** Tells the slot it's in that it changed, so the change is saved and reaches the client. */
    public void changed(Player player) {
        if (worn()) {
            Services.ACCESSORIES.put(player, wornSlot, wornIndex, stack);
        } else {
            player.getInventory().setItem(inventorySlot, stack);
        }
    }

    /**
     * Puts these arrows where vanilla's ammo search will find them, for a shot: in
     * the quiver's own inventory slot, or for a worn quiver in the hand that isn't
     * holding {@code weapon} (vanilla looks in the hands first). Returns what they
     * displaced, for {@link #takeBack}.
     */
    public ItemStack lend(Player player, ItemStack weapon, ItemStack arrows) {
        if (worn()) {
            InteractionHand hand = freeHand(player, weapon);
            ItemStack displaced = player.getItemInHand(hand);
            player.setItemInHand(hand, arrows);
            return displaced;
        }
        player.getInventory().setItem(inventorySlot, arrows);
        return stack;
    }

    /** Puts back what {@link #lend} displaced and returns what's left of the lent arrows. */
    public ItemStack takeBack(Player player, ItemStack weapon, ItemStack displaced) {
        if (worn()) {
            InteractionHand hand = freeHand(player, weapon);
            ItemStack left = player.getItemInHand(hand);
            player.setItemInHand(hand, displaced);
            return left;
        }
        ItemStack left = player.getInventory().getItem(inventorySlot);
        player.getInventory().setItem(inventorySlot, displaced);
        return left;
    }

    private static InteractionHand freeHand(Player player, ItemStack weapon) {
        return player.getOffhandItem() == weapon ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }
}
