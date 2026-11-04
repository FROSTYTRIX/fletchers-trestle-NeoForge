package net.frostytrix.fletcherstrestle.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player holds a charged modular crossbow up, as NeoForge does for any crossbow. */
@Mixin(PlayerRenderer.class)
public abstract class CrossbowArmPoseMixin {
    @WrapOperation(method = "getArmPose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean fletcherstrestle$anyCrossbow(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.CROSSBOW && stack.getItem() instanceof CrossbowItem;
    }
}
