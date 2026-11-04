package net.frostytrix.fletcherstrestle.fabric.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.client.ModClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mouse wheel in game, before it scrolls the hotbar: where NeoForge fires MouseScrollingEvent. */
@Mixin(MouseHandler.class)
public abstract class MouseScrollMixin {
    @Inject(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z", ordinal = 0),
            cancellable = true)
    private void fletcherstrestle$scroll(long window, double xOffset, double yOffset, CallbackInfo callback,
                                         @Local(argsOnly = true, ordinal = 1) double deltaY) {
        if (ModClient.mouseScrolled(deltaY)) {
            callback.cancel();
        }
    }
}
