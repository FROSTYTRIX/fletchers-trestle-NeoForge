package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.fabric.platform.FabricSpawnTypes;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers how a mob was spawned (NeoForge keeps this on the mob itself). */
@Mixin(Mob.class)
public abstract class MobSpawnTypeMixin {
    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void fletcherstrestle$recordSpawnType(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType type, SpawnGroupData data,
                                                  CallbackInfoReturnable<SpawnGroupData> callback) {
        FabricSpawnTypes.record((Mob) (Object) this, type);
    }
}
