package net.frostytrix.fletcherstrestle.fabric.mixin.client;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity joining the client's level, as NeoForge's EntityJoinLevelEvent does there. */
@Mixin(ClientLevel.class)
public abstract class ClientEntityJoinMixin {
    @Inject(method = "addEntity", at = @At("HEAD"))
    private void fletcherstrestle$entityJoin(Entity entity, CallbackInfo callback) {
        GameEvents.entityJoin(entity, (ClientLevel) (Object) this, false);
    }
}
