package net.frostytrix.fletcherstrestle.event;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Gathering for arrows lying loose on the ground: they go into a Gathering
 * quiver before the inventory. Arrows stuck where they landed are handled by
 * {@code AbstractArrowGatheringMixin}, the eagle's deliveries in
 * {@code EagleEntity.depositFetchInventoryTo}.
 */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class QuiverEvents {
    private QuiverEvents() {
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        ItemEntity entity = event.getItemEntity();
        ItemStack stack = entity.getItem();
        if (player.level().isClientSide() || !(stack.getItem() instanceof ArrowItem)) return;
        if (event.canPickup() == TriState.FALSE) return;
        // The same checks vanilla makes before a pickup.
        if (entity.hasPickUpDelay() && event.canPickup() != TriState.TRUE) return;
        if (entity.getTarget() != null && !entity.getTarget().equals(player.getUUID())) return;

        Item item = stack.getItem();
        int before = stack.getCount();
        if (!ModularQuiverItem.gather(player, stack)) return;
        int taken = before - stack.getCount();
        player.take(entity, taken);
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), taken);
        player.onItemPickup(entity);
        if (stack.isEmpty()) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        } else {
            // What didn't fit goes to the inventory the usual way.
            entity.setItem(stack);
        }
    }
}
