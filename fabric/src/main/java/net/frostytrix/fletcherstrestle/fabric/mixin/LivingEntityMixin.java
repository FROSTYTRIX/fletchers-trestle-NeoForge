package net.frostytrix.fletcherstrestle.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Incoming damage and visibility, where NeoForge fires LivingIncomingDamageEvent and LivingVisibilityEvent. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    // After hurt's early outs (invulnerable, client side, already dying, fire resistance), so the
    // handlers only see damage that's going ahead.
    @ModifyVariable(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"),
            argsOnly = true)
    private float fletcherstrestle$incomingDamage(float amount, @Local(argsOnly = true) DamageSource source) {
        return GameEvents.incomingDamage((LivingEntity) (Object) this, source, amount);
    }

    @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
    private double fletcherstrestle$visibility(double percent, @Local(argsOnly = true) @Nullable Entity looking) {
        return percent * GameEvents.visibility((LivingEntity) (Object) this, looking);
    }
}
