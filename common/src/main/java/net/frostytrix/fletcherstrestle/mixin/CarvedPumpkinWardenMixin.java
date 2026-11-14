package net.frostytrix.fletcherstrestle.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.frostytrix.fletcherstrestle.garrison.WardenStatues;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A carved pumpkin set on a Bolt Warden's build turns it into a statue, as one
 * set on iron blocks makes an iron golem; a dispenser facing a build may place
 * the pumpkin. Both hooks chain with other mods hooking the same methods.
 */
@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinWardenMixin {

    @Inject(method = "trySpawnGolem", at = @At("HEAD"), cancellable = true)
    private void fletcherstrestle$buildWarden(Level level, BlockPos pos, CallbackInfo ci) {
        if (WardenStatues.tryBuild(level, pos)) {
            ci.cancel();
        }
    }

    @ModifyReturnValue(method = "canSpawnGolem", at = @At("RETURN"), require = 0)
    private boolean fletcherstrestle$canBuildWarden(boolean original, LevelReader level, BlockPos pos) {
        return original || WardenStatues.canBuild(level, pos);
    }
}
