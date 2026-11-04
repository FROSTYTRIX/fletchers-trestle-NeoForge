package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A projectile about to hit something: where NeoForge fires its ProjectileImpactEvent. */
@Mixin(Projectile.class)
public abstract class ProjectileImpactMixin {
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"))
    private void fletcherstrestle$impact(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> callback) {
        GameEvents.projectileImpact((Projectile) (Object) this, hit);
    }
}
