package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The hand holding "the bow" or "the crossbow" is the one holding any bow or crossbow, as on NeoForge. */
@Mixin(ProjectileUtil.class)
public abstract class WeaponHandMixin {
    @ModifyReturnValue(method = "getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/Item;)Lnet/minecraft/world/InteractionHand;",
            at = @At("RETURN"))
    private static InteractionHand fletcherstrestle$anyBow(InteractionHand hand, LivingEntity shooter, Item weapon) {
        Item held = shooter.getMainHandItem().getItem();
        if (weapon == Items.BOW) return held instanceof BowItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (weapon == Items.CROSSBOW) return held instanceof CrossbowItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return hand;
    }
}
