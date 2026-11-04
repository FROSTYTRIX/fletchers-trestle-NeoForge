package net.frostytrix.fletcherstrestle.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.client.ModClient;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The field of view multiplier: where NeoForge fires ComputeFovModifierEvent. */
@Mixin(AbstractClientPlayer.class)
public abstract class FieldOfViewMixin {
    @ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("RETURN"))
    private float fletcherstrestle$fieldOfView(float fov, @Local(ordinal = 0) float fovModifier) {
        return ModClient.fieldOfView((AbstractClientPlayer) (Object) this, fovModifier, fov);
    }
}
