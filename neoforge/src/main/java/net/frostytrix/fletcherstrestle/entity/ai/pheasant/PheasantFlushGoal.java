package net.frostytrix.fletcherstrestle.entity.ai.pheasant;

import net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Flushes from a threat (see {@link PheasantEntity#findThreat}), then runs on
 * from wherever it lands until the threat is well behind it.
 */
public class PheasantFlushGoal extends Goal {

    private static final double RUN_SPEED = 1.6;
    private static final double SAFE_DISTANCE = 18.0;
    private static final int MAX_TICKS = 160;

    private final PheasantEntity pheasant;
    @Nullable
    private LivingEntity threat;
    private int ticks;

    public PheasantFlushGoal(PheasantEntity pheasant) {
        this.pheasant = pheasant;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        threat = pheasant.findThreat();
        return threat != null;
    }

    @Override
    public boolean canContinueToUse() {
        return threat != null && threat.isAlive() && ticks < MAX_TICKS
                && (pheasant.isFlying() || pheasant.distanceToSqr(threat) < SAFE_DISTANCE * SAFE_DISTANCE);
    }

    @Override
    public void start() {
        ticks = 0;
        if (pheasant.onGround() && !pheasant.isInWater()) {
            pheasant.flush(threat);
        } else {
            runFrom();
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (!pheasant.isFlying() && pheasant.getNavigation().isDone()) {
            runFrom();
        }
    }

    @Override
    public void stop() {
        threat = null;
        pheasant.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void runFrom() {
        Vec3 away = DefaultRandomPos.getPosAway(pheasant, 12, 5, threat.position());
        if (away != null) {
            pheasant.getNavigation().moveTo(away.x, away.y, away.z, RUN_SPEED);
        }
    }
}
