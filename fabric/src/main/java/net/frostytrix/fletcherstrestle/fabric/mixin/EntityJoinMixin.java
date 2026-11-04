package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An entity joining a server level: where NeoForge fires its EntityJoinLevelEvent. */
@Mixin(PersistentEntitySectionManager.class)
public abstract class EntityJoinMixin<T extends EntityAccess> {
    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"))
    private void fletcherstrestle$entityJoin(T access, boolean worldGenSpawned, CallbackInfoReturnable<Boolean> callback) {
        if (access instanceof Entity entity) {
            GameEvents.entityJoin(entity, entity.level(), worldGenSpawned);
        }
    }
}
