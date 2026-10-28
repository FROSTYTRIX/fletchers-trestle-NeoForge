package net.frostytrix.fletcherstrestle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gathering for arrows picked up where they landed. Vanilla hands a stuck arrow
 * straight to the inventory, with no event on the way, so the hand-over is
 * wrapped here: a Gathering quiver takes what it can first. A wrap chains with
 * other mods wrapping the same call, and {@code require = 0} lets the game run
 * on if another mod rewrites this method.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowGatheringMixin {

    @WrapOperation(method = "tryPickup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"),
            require = 0)
    private boolean fletcherstrestle$gatherIntoQuiver(Inventory inventory, ItemStack stack, Operation<Boolean> original) {
        ModularQuiverItem.gather(inventory.player, stack);
        return stack.isEmpty() || original.call(inventory, stack);
    }
}
