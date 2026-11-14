package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** While a player winds it, the warden stands still with its back, and its key, to them. */
public class BeingWoundGoal extends Goal {

    private static final float TURN_SPEED = 12.0f;

    private final GarrisonGolemEntity golem;

    public BeingWoundGoal(GarrisonGolemEntity golem) {
        this.golem = golem;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return WardenWinding.winderOf(golem) != null;
    }

    @Override
    public void start() {
        golem.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        golem.getNavigation().stop();
        Player winder = WardenWinding.winderOf(golem);
        if (winder == null || golem.isRunDown()) return;
        double dx = golem.getX() - winder.getX();
        double dz = golem.getZ() - winder.getZ();
        if (dx * dx + dz * dz < 1.0e-4) return;
        float away = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0f;
        float yaw = Mth.approachDegrees(golem.getYRot(), away, TURN_SPEED);
        golem.setYRot(yaw);
        golem.yBodyRot = yaw;
        golem.setYHeadRot(yaw);
    }
}
