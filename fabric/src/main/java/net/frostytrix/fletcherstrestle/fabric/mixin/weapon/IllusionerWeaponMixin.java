package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Illusioner;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An illusioner's modular bow puts its parts on the arrow, as NeoForge's customArrow does. */
@Mixin(Illusioner.class)
public abstract class IllusionerWeaponMixin {
    @WrapOperation(method = "performRangedAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getMobArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"))
    private AbstractArrow fletcherstrestle$customArrow(LivingEntity shooter, ItemStack arrow, float velocity, ItemStack weapon,
                                                       Operation<AbstractArrow> original) {
        AbstractArrow shot = original.call(shooter, arrow, velocity, weapon);
        return weapon.getItem() instanceof ModularBowItem bow ? bow.customArrow(shot, arrow, weapon) : shot;
    }
}
