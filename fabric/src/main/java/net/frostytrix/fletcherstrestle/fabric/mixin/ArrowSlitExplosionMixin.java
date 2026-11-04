package net.frostytrix.fletcherstrestle.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.frostytrix.fletcherstrestle.block.custom.ArrowSlitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** A disguised arrow slit resists explosions like its disguise, as NeoForge's position-aware resistance lets it. */
@Mixin(ExplosionDamageCalculator.class)
public abstract class ArrowSlitExplosionMixin {
    @ModifyReturnValue(method = "getBlockExplosionResistance", at = @At("RETURN"))
    private Optional<Float> fletcherstrestle$disguiseResistance(Optional<Float> resistance, Explosion explosion,
                                                                BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
        if (state.getBlock() instanceof ArrowSlitBlock slit) {
            return Optional.of(Math.max(slit.getExplosionResistance(state, level, pos, explosion), fluid.getExplosionResistance()));
        }
        return resistance;
    }
}
