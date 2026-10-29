package net.frostytrix.fletcherstrestle.entity.ai.deer;

import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Now and then lowers its head to graze for two seconds, standing still. Unlike a
 * sheep it leaves the grass as it is.
 */
public class DeerGrazeGoal extends Goal {

    private final DeerEntity deer;
    private int ticks;

    public DeerGrazeGoal(DeerEntity deer) {
        this.deer = deer;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (deer.getRandom().nextInt(deer.isBaby() ? 60 : 240) != 0) return false;
        return deer.onGround() && deer.level().getBlockState(deer.blockPosition().below()).is(BlockTags.DIRT);
    }

    @Override
    public boolean canContinueToUse() {
        return ticks > 0;
    }

    @Override
    public void start() {
        ticks = DeerEntity.GRAZE_TICKS;
        deer.getNavigation().stop();
        deer.level().broadcastEntityEvent(deer, DeerEntity.EVENT_GRAZE);
    }

    @Override
    public void tick() {
        ticks--;
    }
}
