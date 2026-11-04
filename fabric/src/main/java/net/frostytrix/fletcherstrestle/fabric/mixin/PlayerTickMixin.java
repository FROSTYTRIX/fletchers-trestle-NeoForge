package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The end of a player's tick, on both sides, as NeoForge's PlayerTickEvent.Post. */
@Mixin(Player.class)
public abstract class PlayerTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void fletcherstrestle$playerTick(CallbackInfo callback) {
        GameEvents.playerTick((Player) (Object) this);
    }
}
