package net.frostytrix.fletcherstrestle.fabric.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Reaches CropBlock's protected growth speed. Never placed: it only exists to call that method. */
final class CropGrowth extends CropBlock {
    private CropGrowth() {
        super(null);
    }

    static float speed(BlockState state, BlockGetter level, BlockPos pos) {
        return getGrowthSpeed(state.getBlock(), level, pos);
    }
}
