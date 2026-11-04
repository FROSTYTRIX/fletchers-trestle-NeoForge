package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The end of an arrow's tick: the only entity tick the mod listens to (NeoForge's EntityTickEvent.Post). */
@Mixin(AbstractArrow.class)
public abstract class ArrowTickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void fletcherstrestle$arrowTick(CallbackInfo callback) {
        GameEvents.entityTick((AbstractArrow) (Object) this);
    }
}
