package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before a player picks up an item, as NeoForge's ItemEntityPickupEvent.Pre (Gathering takes arrows first). */
@Mixin(ItemEntity.class)
public abstract class ItemPickupMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void fletcherstrestle$pickup(Player player, CallbackInfo callback) {
        if (GameEvents.itemPickup(player, (ItemEntity) (Object) this, null)) {
            callback.cancel();
        }
    }
}
