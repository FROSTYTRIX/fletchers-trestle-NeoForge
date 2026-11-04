package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A skeleton with any bow shoots it, and a modular bow puts its parts on the arrow (NeoForge's customArrow). */
@Mixin(AbstractSkeleton.class)
public abstract class SkeletonWeaponMixin {
    @WrapOperation(method = "reassessWeaponGoal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean fletcherstrestle$anyBow(ItemStack stack, Item item, Operation<Boolean> original) {
        return original.call(stack, item) || item == Items.BOW && stack.getItem() instanceof BowItem;
    }

    @WrapOperation(method = "performRangedAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/AbstractSkeleton;getArrow(Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"))
    private AbstractArrow fletcherstrestle$customArrow(AbstractSkeleton skeleton, ItemStack arrow, float velocity, ItemStack weapon,
                                                       Operation<AbstractArrow> original) {
        AbstractArrow shot = original.call(skeleton, arrow, velocity, weapon);
        return weapon.getItem() instanceof ModularBowItem bow ? bow.customArrow(shot, arrow, weapon) : shot;
    }
}
