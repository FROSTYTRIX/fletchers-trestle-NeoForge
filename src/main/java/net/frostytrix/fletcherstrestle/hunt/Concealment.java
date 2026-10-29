package net.frostytrix.fletcherstrestle.hunt;

import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How hard a player is to notice. Mobs use it through the visibility event, game
 * animals through {@link #notices}.
 *
 * <p>Hunting garb ({@code #fletcherstrestle:hunting_garb}) on the head and the
 * body each count for half. How much it hides depends on posture: most when
 * sneaking and still, less when sneaking on the move, a little when upright.
 * Loosing an arrow gives the hunter away for {@link #REVEAL_TICKS}.</p>
 */
public final class Concealment {
    private Concealment() {
    }

    /** How long a shot gives the hunter away, in ticks. */
    public static final int REVEAL_TICKS = 60;

    /** What full garb takes off how noticeable you are, by posture. */
    private static final double HIDDEN_STILL = 0.5;
    private static final double HIDDEN_SNEAKING = 0.25;
    private static final double HIDDEN_UPRIGHT = 0.1;
    /** Game sees through sneaking less well than mobs do, garb or not. */
    private static final double GAME_SNEAKING = 0.6;
    /** Horizontal speed squared under which a player counts as still. */
    private static final double STILL_SPEED_SQR = 0.0004;

    /** When each player last loosed an arrow, in game time. */
    private static final Map<UUID, Long> LAST_SHOT = new ConcurrentHashMap<>();
    /** When each player last loosed from hiding, so every arrow of a multishot volley counts. */
    private static final Map<UUID, Long> LAST_AMBUSH = new ConcurrentHashMap<>();

    /** Marks a player as having just shot. */
    public static void reveal(Player player) {
        LAST_SHOT.put(player.getUUID(), player.level().getGameTime());
    }

    /**
     * A player looses an arrow: whether it flies from hiding. Either way the shot
     * gives them away, but the other arrows of the same volley still count.
     */
    public static boolean loose(Player player) {
        long now = player.level().getGameTime();
        Long volley = LAST_AMBUSH.get(player.getUUID());
        if (volley != null && volley == now) return true;
        boolean ambush = hidden(player);
        if (ambush) LAST_AMBUSH.put(player.getUUID(), now);
        reveal(player);
        return ambush;
    }

    public static void forget(Player player) {
        LAST_SHOT.remove(player.getUUID());
        LAST_AMBUSH.remove(player.getUUID());
    }

    public static boolean revealed(Player player) {
        Long shot = LAST_SHOT.get(player.getUUID());
        return shot != null && player.level().getGameTime() - shot < REVEAL_TICKS;
    }

    /** How much garb the player has on: 0, 0.5 or 1. */
    public static double garb(LivingEntity entity) {
        double garb = 0.0;
        if (entity.getItemBySlot(EquipmentSlot.HEAD).is(ModTags.Items.HUNTING_GARB)) garb += 0.5;
        if (entity.getItemBySlot(EquipmentSlot.CHEST).is(ModTags.Items.HUNTING_GARB)) garb += 0.5;
        return garb;
    }

    public static boolean still(Player player) {
        return player.getDeltaMovement().horizontalDistanceSqr() < STILL_SPEED_SQR;
    }

    /**
     * What a player's garb multiplies how noticeable they are by: 1 with none, or
     * just after a shot, down to 0.5 in full garb, sneaking and still.
     */
    public static double factor(Player player) {
        double garb = garb(player);
        if (garb == 0.0 || revealed(player)) return 1.0;
        double hidden = !player.isShiftKeyDown() ? HIDDEN_UPRIGHT : still(player) ? HIDDEN_STILL : HIDDEN_SNEAKING;
        return 1.0 - garb * hidden;
    }

    /** Whether the player is hidden enough for a shot to count as an ambush. */
    public static boolean hidden(Player player) {
        return garb(player) > 0.0 && player.isShiftKeyDown() && !revealed(player);
    }

    /**
     * Whether a wary animal spots {@code player} within {@code radius} blocks,
     * scaled down by the player's garb and sneaking, and only in plain sight.
     */
    public static boolean notices(LivingEntity animal, Player player, double radius) {
        if (player.isSpectator() || player.isCreative() || !player.isAlive()) return false;
        double scaled = radius * factor(player) * (player.isShiftKeyDown() ? GAME_SNEAKING : 1.0);
        return animal.distanceToSqr(player) <= scaled * scaled && animal.hasLineOfSight(player);
    }

    /** The nearest player {@code animal} notices within {@code radius}, or null. */
    public static Player nearestNoticed(LivingEntity animal, double radius) {
        return nearestNoticed(animal, radius, player -> true);
    }

    /** The nearest player {@code animal} notices within {@code radius} and {@code counts}, or null. */
    public static Player nearestNoticed(LivingEntity animal, double radius, java.util.function.Predicate<Player> counts) {
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player player : animal.level().players()) {
            double distance = animal.distanceToSqr(player);
            if (distance < best && counts.test(player) && notices(animal, player, radius)) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }
}
