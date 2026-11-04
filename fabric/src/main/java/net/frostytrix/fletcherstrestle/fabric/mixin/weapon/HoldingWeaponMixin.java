package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Holding "a bow" counts any bow, and "a crossbow" any crossbow, as NeoForge makes every vanilla
 * check do: skeletons and pillagers armed with a modular weapon then use it.
 */
@Mixin(LivingEntity.class)
public abstract class HoldingWeaponMixin {
    @ModifyReturnValue(method = "isHolding(Lnet/minecraft/world/item/Item;)Z", at = @At("RETURN"))
    private boolean fletcherstrestle$anyBow(boolean holding, Item item) {
        if (holding) return true;
        LivingEntity self = (LivingEntity) (Object) this;
        if (item == Items.BOW) return self.isHolding(stack -> stack.getItem() instanceof BowItem);
        if (item == Items.CROSSBOW) return self.isHolding(stack -> stack.getItem() instanceof CrossbowItem);
        return false;
    }
}
