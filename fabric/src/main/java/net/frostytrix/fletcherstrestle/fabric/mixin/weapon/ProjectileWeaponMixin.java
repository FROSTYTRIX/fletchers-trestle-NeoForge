package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A modular bow's arrows get its parts however they're made, as NeoForge's customArrow does. */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponMixin {
    @ModifyReturnValue(method = "createProjectile", at = @At("RETURN"))
    private Projectile fletcherstrestle$customArrow(Projectile projectile, @Local(argsOnly = true, ordinal = 0) ItemStack weapon,
                                                    @Local(argsOnly = true, ordinal = 1) ItemStack ammo) {
        if ((Object) this instanceof ModularBowItem bow && projectile instanceof AbstractArrow arrow) {
            return bow.customArrow(arrow, ammo, weapon);
        }
        return projectile;
    }
}
