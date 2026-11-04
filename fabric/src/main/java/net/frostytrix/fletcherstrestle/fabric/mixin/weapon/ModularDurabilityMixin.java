package net.frostytrix.fletcherstrestle.fabric.mixin.weapon;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A modular weapon's durability comes from its riser, through NeoForge's getMaxDamage hook there. */
@Mixin(ItemStack.class)
public abstract class ModularDurabilityMixin {
    @ModifyReturnValue(method = "getMaxDamage", at = @At("RETURN"))
    private int fletcherstrestle$riserDurability(int max) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof ModularBowItem bow) return bow.getMaxDamage(stack);
        if (stack.getItem() instanceof ModularCrossbowItem crossbow) return crossbow.getMaxDamage(stack);
        return max;
    }
}
