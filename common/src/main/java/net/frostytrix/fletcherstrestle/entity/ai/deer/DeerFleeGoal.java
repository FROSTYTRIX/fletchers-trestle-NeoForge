package net.frostytrix.fletcherstrestle.entity.ai.deer;

import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Bolts from a threat (see {@link DeerEntity#findThreat}) with a snort, tail up,
 * and passes the alarm to the herd. Keeps running in long bounds until the threat
 * is far behind or it has run for ten seconds, and for at least two seconds even
 * when the threat was far off to begin with (a long shot). A threat it has just
 * left behind doesn't set it off again while it stays out of range.
 */
public class DeerFleeGoal extends Goal {

    private static final double SPEED = 2.1;
    /** How far it runs from the threat before it stops, in blocks. */
    private static final double SAFE_DISTANCE = 24.0;
    private static final int MAX_TICKS = 200;
    /** How long it runs at the least, however far away the threat is. */
    private static final int MIN_TICKS = 40;

    private final DeerEntity deer;
    @Nullable
    private LivingEntity threat;
    private int ticks;
    /** What it last ran from and when it stopped, so it doesn't bolt again from something already far behind. */
    @Nullable
    private LivingEntity escaped;
    private int escapedAt;

    public DeerFleeGoal(DeerEntity deer) {
        this.deer = deer;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        threat = deer.findThreat();
        if (threat == null) return false;
        boolean outOfRange = deer.distanceToSqr(threat) >= SAFE_DISTANCE * SAFE_DISTANCE;
        // unless it hits the deer again: a second long shot still sends it off
        boolean justEscaped = threat == escaped && deer.tickCount - escapedAt < DeerEntity.THREAT_MEMORY
                && deer.getLastHurtByMobTimestamp() <= escapedAt;
        return !(outOfRange && justEscaped);
    }

    @Override
    public boolean canContinueToUse() {
        return threat != null && threat.isAlive() && ticks < MAX_TICKS
                && (ticks < MIN_TICKS || deer.distanceToSqr(threat) < SAFE_DISTANCE * SAFE_DISTANCE);
    }

    @Override
    public void start() {
        ticks = 0;
        deer.setAlert(true);
        deer.playSound(ModSounds.DEER_ALARM.get(), 1.0f, deer.getVoicePitch());
        deer.alarmHerd(threat);
        runFrom();
    }

    @Override
    public void tick() {
        ticks++;
        if (deer.getNavigation().isDone() || (ticks % 20 == 0 && deer.distanceToSqr(threat) < 100.0)) {
            runFrom();
        }
    }

    @Override
    public void stop() {
        escaped = threat;
        escapedAt = deer.tickCount;
        threat = null;
        deer.setAlert(false);
        deer.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void runFrom() {
        Vec3 away = DefaultRandomPos.getPosAway(deer, 16, 7, threat.position());
        if (away != null) {
            deer.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
        }
    }
}
