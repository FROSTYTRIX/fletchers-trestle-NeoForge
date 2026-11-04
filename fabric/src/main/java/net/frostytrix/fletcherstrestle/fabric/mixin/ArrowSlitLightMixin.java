package net.frostytrix.fletcherstrestle.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.frostytrix.fletcherstrestle.block.custom.ArrowSlitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A disguised arrow slit gives off its disguise's light, as NeoForge's position-aware light emission lets it. */
@Mixin(BlockLightEngine.class)
// Extends the light engine (raw: its storage type is protected) to reach its chunk source.
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class ArrowSlitLightMixin extends LightEngine {
    private ArrowSlitLightMixin() {
        super(null, null);
    }

    @ModifyExpressionValue(method = "getEmission", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getLightEmission()I"))
    private int fletcherstrestle$disguiseLight(int emission, @Local(argsOnly = true) long packedPos,
                                               @Local(argsOnly = true) BlockState state) {
        if (state.getBlock() instanceof ArrowSlitBlock slit && this.chunkSource.getLevel() != null) {
            return slit.getLightEmission(state, this.chunkSource.getLevel(), BlockPos.of(packedPos));
        }
        return emission;
    }
}
