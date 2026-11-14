package net.frostytrix.fletcherstrestle.garrison;

import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.progression.GarrisonTrigger;
import net.frostytrix.fletcherstrestle.progression.ModCriteria;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The hand-off of a warden's bolts, and Field of Fire. Building and winding a
 * warden are in {@link WardenStatues} and {@link WardenWinding}.
 */
public final class GarrisonEvents {
    /** How many posts a garrison needs for Field of Fire. */
    private static final int FIELD_OF_FIRE_POSTS = 3;

    private GarrisonEvents() {
    }

    /**
     * Field of Fire: a captain shot down by a warden whose garrison has at least
     * {@link #FIELD_OF_FIRE_POSTS} posts. It goes to the warden's owner.
     */
    public static void onCaptainDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Raider raider) || !raider.isCaptain()) return;
        if (!(source.getEntity() instanceof GarrisonGolemEntity golem)) return;
        if (!(golem.level() instanceof ServerLevel level) || golem.getOwner() == null) return;
        if (CrewPostGoal.nearbyPosts(golem, level).size() < FIELD_OF_FIRE_POSTS) return;
        if (level.getPlayerByUUID(golem.getOwner()) instanceof ServerPlayer owner) {
            ModCriteria.GARRISON.get().trigger(owner, GarrisonTrigger.FIELD_OF_FIRE);
        }
    }

    /**
     * A golem's bolts leave from the crossbow on the post, not from the golem's
     * head, and they can be picked back up: the ammunition was the player's.
     *
     * <p>The crossbow rests just above the post's turntable, so a bolt fired
     * steeply down would bury itself in its own stand. It starts where its path
     * leaves the post's block instead; the post's sight checks leave that block
     * out the same way.</p>
     */
    public static void onBoltJoin(Entity entity, Level level, boolean loadedFromDisk) {
        if (loadedFromDisk || !(entity instanceof AbstractArrow arrow)) return;
        if (!(arrow.getOwner() instanceof GarrisonGolemEntity golem)) return;
        Vec3 muzzle = golem.muzzle();
        if (muzzle != null) {
            BlockPos post = golem.firingFrom();
            Vec3 heading = arrow.getDeltaMovement();
            double out = post != null && heading.lengthSqr() > 1.0E-6
                    ? exitDistance(muzzle, heading.normalize(), new AABB(post)) : 0.0;
            arrow.setPos(out > 0.0 ? muzzle.add(heading.normalize().scale(out + 0.05)) : muzzle);
        }
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
    }

    /** How far along a ray it leaves a box it passes through, or 0 if it misses the box. */
    private static double exitDistance(Vec3 from, Vec3 dir, AABB box) {
        double enter = Double.NEGATIVE_INFINITY;
        double exit = Double.POSITIVE_INFINITY;
        double[] start = {from.x, from.y, from.z};
        double[] step = {dir.x, dir.y, dir.z};
        double[] min = {box.minX, box.minY, box.minZ};
        double[] max = {box.maxX, box.maxY, box.maxZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(step[axis]) < 1.0E-9) {
                if (start[axis] < min[axis] || start[axis] > max[axis]) return 0.0;
                continue;
            }
            double a = (min[axis] - start[axis]) / step[axis];
            double b = (max[axis] - start[axis]) / step[axis];
            enter = Math.max(enter, Math.min(a, b));
            exit = Math.min(exit, Math.max(a, b));
        }
        return exit > Math.max(enter, 0.0) ? exit : 0.0;
    }
}
