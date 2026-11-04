package net.frostytrix.fletcherstrestle.neoforge.mixin;

import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Sends a modular arrow's true velocity with its spawn packet, which clamps it. The arrow already
 * has {@code writeSpawnData} and {@code readSpawnData}; this only tells NeoForge to call them.
 */
@Mixin(ModularArrowEntity.class)
public abstract class ModularArrowSpawnDataMixin implements IEntityWithComplexSpawn {
}
