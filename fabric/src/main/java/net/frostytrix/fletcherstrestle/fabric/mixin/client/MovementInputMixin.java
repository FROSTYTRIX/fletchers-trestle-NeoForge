package net.frostytrix.fletcherstrestle.fabric.mixin.client;

import net.frostytrix.fletcherstrestle.client.ModClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The movement keys, read for this tick: where NeoForge fires MovementInputUpdateEvent. */
@Mixin(LocalPlayer.class)
public abstract class MovementInputMixin {
    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;tick(ZF)V", shift = At.Shift.AFTER))
    private void fletcherstrestle$movementInput(CallbackInfo callback) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        ModClient.movementInput(self, self.input);
    }
}
