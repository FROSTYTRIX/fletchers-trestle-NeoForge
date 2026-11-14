package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * A warden whose spring is spent shuffles to the middle of its block, squares
 * up and slumps, and then turns into a statue ({@link WardenStatues#freeze}).
 * Where there's no room for one it stays slumped, and tries again now and then.
 */
public class RunDownGoal extends Goal {

    private static final int RETRY = 20;

    private final GarrisonGolemEntity golem;
    private int ticks;

    public RunDownGoal(GarrisonGolemEntity golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return golem.isRunDown();
    }

    @Override
    public void start() {
        ticks = 0;
        golem.getNavigation().stop();
        golem.setGarrisonState(GarrisonGolemEntity.RUNNING_DOWN);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // Whatever it was doing may have reset its state on the way out.
        golem.setGarrisonState(GarrisonGolemEntity.RUNNING_DOWN);
        golem.getNavigation().stop();
        ticks++;

        float square = Math.round(golem.getYRot() / 90.0f) * 90.0f;
        float yaw = Mth.approachDegrees(golem.getYRot(), square, 3.0f);
        golem.setYRot(yaw);
        golem.yBodyRot = yaw;
        golem.setYHeadRot(yaw);
        if (golem.onGround()) {
            Vec3 middle = Vec3.atBottomCenterOf(golem.blockPosition());
            Vec3 motion = golem.getDeltaMovement();
            golem.setDeltaMovement((middle.x - golem.getX()) * 0.08, motion.y, (middle.z - golem.getZ()) * 0.08);
        }

        if (ticks >= GarrisonGolemEntity.RUN_DOWN_TICKS && (ticks - GarrisonGolemEntity.RUN_DOWN_TICKS) % RETRY == 0
                && golem.onGround()) {
            golem.setYRot(square);
            WardenStatues.freeze(golem);
        }
    }
}
