package net.frostytrix.fletcherstrestle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Camera moves for the showcase videos, worked out every frame rather than every
 * tick so they come out smooth. Development only: {@link ShowcaseDirector} drives it.
 *
 * <p>The free camera films from somewhere else while the player stays where they
 * are, so the player can still walk, sneak and shoot in front of it. Moves are
 * timed in client ticks. The player's own turns ({@link #turnActor}) are eased the
 * same way, for first-person shots.</p>
 */
public final class ShowcaseCamera {

    public record Pose(double x, double y, double z, float yaw, float pitch) {
        Pose lerp(Pose to, double f) {
            return new Pose(Mth.lerp(f, x, to.x), Mth.lerp(f, y, to.y), Mth.lerp(f, z, to.z),
                    (float) (yaw + Mth.wrapDegrees(to.yaw - yaw) * f), (float) Mth.lerp(f, pitch, to.pitch));
        }

        Pose facing(Vec3 target) {
            double dx = target.x - x;
            double dy = target.y - y;
            double dz = target.z - z;
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            return new Pose(x, y, z, yaw, pitch);
        }
    }

    /** How a move speeds up and slows down. */
    public enum Ease {
        LINEAR, SMOOTH, IN, OUT;

        double apply(double t) {
            t = Mth.clamp(t, 0.0, 1.0);
            return switch (this) {
                case LINEAR -> t;
                case SMOOTH -> t * t * (3.0 - 2.0 * t);
                case IN -> t * t;
                case OUT -> 1.0 - (1.0 - t) * (1.0 - t);
            };
        }
    }

    private static boolean on;
    private static boolean showPlayer;

    private static Pose from = new Pose(0, 0, 0, 0, 0);
    private static Pose to = from;
    private static double start;
    private static double length;
    private static Ease ease = Ease.SMOOTH;

    @Nullable
    private static Vec3 orbitCentre;
    private static double orbitRadius;
    private static double orbitHeight;
    private static double orbitFrom;
    private static double orbitTo;

    @Nullable
    private static Entity followed;
    private static Vec3 followOffset = Vec3.ZERO;
    /** Where the ride last was: a removed entity's old and new positions stay apart, so it would shake between them. */
    @Nullable
    private static Pose followPose;

    @Nullable
    private static Entity tracked;
    @Nullable
    private static Vec3 trackedPoint;
    private static double trackHeight;
    /** Ticks the camera's aim takes to catch up with what it tracks; 0 aims straight at it. */
    private static double trackLag;
    private static boolean aiming;
    private static float aimYaw;
    private static float aimPitch;
    private static double lastTime = Double.NaN;

    @Nullable
    private static Pose current;

    private static float actorFromYaw;
    private static float actorFromPitch;
    private static float actorToYaw;
    private static float actorToPitch;
    private static double actorStart;
    private static double actorLength = -1.0;
    private static Ease actorEase = Ease.SMOOTH;
    /** An entity the player's head follows (it walks towards it with the forward key), or null. */
    @Nullable
    private static Entity actorTarget;
    private static double actorTargetHeight;
    private static double actorTargetLag;
    private static double actorLastTime = Double.NaN;

    private ShowcaseCamera() {
    }

    public static boolean isOn() {
        return on;
    }

    /** Turns the free camera on where the game's camera is now. */
    public static void start(Minecraft minecraft) {
        var camera = minecraft.gameRenderer.getMainCamera();
        Vec3 at = camera.getPosition();
        Pose here = new Pose(at.x, at.y, at.z, camera.getYRot(), camera.getXRot());
        on = true;
        showPlayer = minecraft.player != null && !minecraft.player.isSpectator();
        clearMoves();
        from = to = current = here;
        length = 0.0;
    }

    public static void stop() {
        on = false;
        clearMoves();
        untrack();
        current = null;
    }

    /** Whether the free camera shows the player (it never shows a spectator: they'd be a floating head). */
    public static void showPlayer(boolean show) {
        showPlayer = show;
    }

    public static void jump(Pose pose) {
        clearMoves();
        from = to = current = pose;
        length = 0.0;
        aiming = false;
    }

    /** Moves to {@code target} over {@code ticks}; a null yaw keeps the current aim. */
    public static void glide(double now, double ticks, double x, double y, double z, @Nullable Float yaw, @Nullable Float pitch, Ease how) {
        Pose here = current != null ? current : to;
        clearMoves();
        from = here;
        to = new Pose(x, y, z, yaw != null ? yaw : here.yaw, pitch != null ? pitch : here.pitch);
        start = now;
        length = ticks;
        ease = how;
    }

    /** Circles {@code centre} at {@code radius}, {@code height} above it, from one yaw to another, looking at it. */
    public static void orbit(double now, double ticks, Vec3 centre, double radius, double height, double fromYaw, double toYaw, Ease how) {
        clearMoves();
        orbitCentre = centre;
        orbitRadius = radius;
        orbitHeight = height;
        orbitFrom = fromYaw;
        orbitTo = toYaw;
        start = now;
        length = ticks;
        ease = how;
    }

    /** Rides along with an entity, {@code offset} from its feet. */
    public static void follow(Entity entity, Vec3 offset) {
        clearMoves();
        followed = entity;
        followOffset = offset;
        followPose = null;
    }

    public static void track(Entity entity, double height, double lag) {
        tracked = entity;
        trackedPoint = null;
        trackHeight = height;
        trackLag = lag;
    }

    public static void track(Vec3 point, double lag) {
        tracked = null;
        trackedPoint = point;
        trackLag = lag;
    }

    public static void untrack() {
        tracked = null;
        trackedPoint = null;
        aiming = false;
    }

    /** Turns the player's head to {@code yaw}/{@code pitch} over {@code ticks}. */
    public static void turnActor(LocalPlayer player, double now, double ticks, float yaw, float pitch, Ease how) {
        actorFromYaw = player.getYRot();
        actorFromPitch = player.getXRot();
        actorToYaw = actorFromYaw + Mth.wrapDegrees(yaw - actorFromYaw);
        actorToPitch = pitch;
        actorStart = now;
        actorLength = Math.max(ticks, 0.0);
        actorEase = how;
    }

    /** Keeps the player's head turned to {@code target}, catching up over about {@code lag} ticks. */
    public static void trackActor(@Nullable Entity target, double height, double lag) {
        actorTarget = target;
        actorTargetHeight = height;
        actorTargetLag = lag;
        // with a lag the turn to a new target eases in from where the actor looks now; without one it snaps
        actorLastTime = lag > 0.0 ? ShowcaseDirector.time(0.0f) : Double.NaN;
        actorLength = -1.0;
    }

    private static void clearMoves() {
        orbitCentre = null;
        followed = null;
        followPose = null;
    }

    /** Called as the game's camera is set up for a frame, before it reads the player's rotation. */
    public static void beforeSetup(Entity entity, float partialTick) {
        if (!(entity instanceof LocalPlayer player)) return;
        double now = ShowcaseDirector.time(partialTick);
        if (actorTarget != null && !actorTarget.isRemoved()) {
            Vec3 eye = player.getEyePosition(partialTick);
            Pose wanted = new Pose(eye.x, eye.y, eye.z, 0, 0)
                    .facing(actorTarget.getPosition(partialTick).add(0.0, actorTargetHeight, 0.0));
            float yaw = player.getYRot();
            float pitch = player.getXRot();
            double k = actorTargetLag <= 0.0 || Double.isNaN(actorLastTime) ? 1.0
                    : 1.0 - Math.exp(-Math.max(0.0, now - actorLastTime) / actorTargetLag);
            yaw += (float) (Mth.wrapDegrees(wanted.yaw() - yaw) * k);
            pitch += (float) ((wanted.pitch() - pitch) * k);
            actorLastTime = now;
            player.setYRot(yaw);
            player.yRotO = yaw;
            player.setXRot(pitch);
            player.xRotO = pitch;
            player.setYHeadRot(yaw);
            player.yHeadRotO = yaw;
            return;
        }
        if (actorLength < 0.0) return;
        double f = actorLength == 0.0 ? 1.0 : actorEase.apply((now - actorStart) / actorLength);
        float yaw = (float) Mth.lerp(f, actorFromYaw, actorToYaw);
        float pitch = (float) Mth.lerp(f, actorFromPitch, actorToPitch);
        player.setYRot(yaw);
        player.yRotO = yaw;
        player.setXRot(pitch);
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
        if (f >= 1.0) actorLength = -1.0;
    }

    /** The free camera's pose for this frame, or null when it's off. */
    @Nullable
    public static Pose afterSetup(float partialTick) {
        if (!on) return null;
        double now = ShowcaseDirector.time(partialTick);
        double f = length <= 0.0 ? 1.0 : ease.apply((now - start) / length);
        Pose pose;
        Vec3 look = null;
        if (orbitCentre != null) {
            double yaw = Math.toRadians(Mth.lerp(f, orbitFrom, orbitTo));
            pose = new Pose(orbitCentre.x + Math.sin(yaw) * orbitRadius, orbitCentre.y + orbitHeight,
                    orbitCentre.z - Math.cos(yaw) * orbitRadius, 0, 0);
            look = orbitCentre;
        } else if (followed != null) {
            if (!followed.isRemoved() || followPose == null) {
                Vec3 at = followed.getPosition(partialTick).add(followOffset);
                followPose = new Pose(at.x, at.y, at.z, to.yaw, to.pitch);
            }
            pose = followPose;
        } else {
            pose = from.lerp(to, f);
        }
        // Once what it tracks is gone (a mob that died), it keeps looking where it last was.
        boolean holdAim = false;
        if (tracked != null) {
            if (!tracked.isRemoved()) {
                look = tracked.getPosition(partialTick).add(0.0, trackHeight, 0.0);
            } else {
                holdAim = aiming;
            }
        } else if (trackedPoint != null) {
            look = trackedPoint;
        }
        if (holdAim) {
            pose = new Pose(pose.x, pose.y, pose.z, aimYaw, aimPitch);
        } else if (look != null) {
            Pose wanted = pose.facing(look);
            if (aiming && trackLag > 0.0 && !Double.isNaN(lastTime)) {
                double k = 1.0 - Math.exp(-Math.max(0.0, now - lastTime) / trackLag);
                aimYaw += (float) (Mth.wrapDegrees(wanted.yaw - aimYaw) * k);
                aimPitch += (float) ((wanted.pitch - aimPitch) * k);
            } else {
                aimYaw = wanted.yaw;
                aimPitch = wanted.pitch;
            }
            aiming = true;
            pose = new Pose(pose.x, pose.y, pose.z, aimYaw, aimPitch);
        } else {
            aiming = false;
        }
        lastTime = now;
        current = pose;
        return pose;
    }

    public static boolean showsPlayer() {
        return showPlayer;
    }
}
