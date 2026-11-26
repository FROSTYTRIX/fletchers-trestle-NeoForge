package net.frostytrix.fletcherstrestle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The third-person crossbow pose pulls the string back over vanilla's 1.25 s charge.
 * A modular crossbow loads in its own time (wood, tuning, magazine), so the arms
 * follow that instead. {@code require = 0}: without it the pose keeps vanilla's timing.
 */
@Mixin(AnimationUtils.class)
public abstract class AnimationUtilsMixin {

    @ModifyExpressionValue(method = "animateCrossbowCharge", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I"),
            require = 0)
    private static int fletcherstrestle$crossbowChargeTime(int original, @Local(argsOnly = true) LivingEntity entity) {
        ItemStack stack = entity.getUseItem();
        if (stack.getItem() instanceof ModularCrossbowItem crossbow) {
            return crossbow.requiredChargeTicks(stack, entity);
        }
        return original;
    }
}
