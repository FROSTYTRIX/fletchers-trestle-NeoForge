package net.frostytrix.fletcherstrestle.event;

import org.jetbrains.annotations.Nullable;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Gathering for arrows lying loose on the ground: they go into a Gathering
 * quiver before the inventory. Arrows stuck where they landed are handled by
 * {@code AbstractArrowGatheringMixin}, the eagle's deliveries in
 * {@code EagleEntity.depositFetchInventoryTo}.
 */
public final class QuiverEvents {
    private QuiverEvents() {
    }

    /**
     * Before a player picks up an item. {@code forced} is another mod's say on it (true: even with a
     * pickup delay; false: not at all), null if none. True if the quiver took the whole stack, so
     * the pickup is done.
     */
    public static boolean onItemPickup(Player player, ItemEntity entity, @Nullable Boolean forced) {
        ItemStack stack = entity.getItem();
        if (player.level().isClientSide() || !(stack.getItem() instanceof ArrowItem)) return false;
        if (Boolean.FALSE.equals(forced)) return false;
        // The same checks vanilla makes before a pickup.
        if (entity.hasPickUpDelay() && !Boolean.TRUE.equals(forced)) return false;
        if (entity.target != null && !entity.target.equals(player.getUUID())) return false;

        Item item = stack.getItem();
        int before = stack.getCount();
        if (!ModularQuiverItem.gather(player, stack)) return false;
        int taken = before - stack.getCount();
        player.take(entity, taken);
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), taken);
        player.onItemPickup(entity);
        if (stack.isEmpty()) {
            entity.discard();
            return true;
        }
        // What didn't fit goes to the inventory the usual way.
        entity.setItem(stack);
        return false;
    }
}
