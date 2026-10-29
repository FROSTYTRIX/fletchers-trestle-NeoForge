package net.frostytrix.fletcherstrestle.entity.ai.deer;

import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.frostytrix.fletcherstrestle.hunt.Concealment;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Stops and stares at a player it spots from a distance, head up, for a few
 * seconds, then goes back to what it was doing for a while. Closer than that and
 * {@link DeerFleeGoal} takes over.
 */
public class DeerWatchGoal extends Goal {

    private static final int COOLDOWN = 100;

    private final DeerEntity deer;
    @Nullable
    private Player watched;
    private int ticks;
    private int cooldown;

    public DeerWatchGoal(DeerEntity deer) {
        this.deer = deer;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        watched = Concealment.nearestNoticed(deer, DeerEntity.WATCH_RADIUS, player -> !deer.offersFood(player));
        return watched != null;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks > 0 && watched != null && Concealment.notices(deer, watched, DeerEntity.WATCH_RADIUS);
    }

    @Override
    public void start() {
        ticks = 40 + deer.getRandom().nextInt(60);
        deer.getNavigation().stop();
        deer.setAlert(true);
    }

    @Override
    public void tick() {
        ticks--;
        deer.getLookControl().setLookAt(watched, 30.0f, 30.0f);
    }

    @Override
    public void stop() {
        watched = null;
        cooldown = COOLDOWN;
        deer.setAlert(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
