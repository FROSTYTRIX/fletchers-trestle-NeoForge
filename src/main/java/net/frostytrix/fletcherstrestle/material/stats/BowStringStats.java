package net.frostytrix.fletcherstrestle.material.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-material numeric stats for a bow string.
 *
 * @param velocityMultiplier multiplier applied to the projectile's initial speed
 * @param durabilityCost     durability consumed per shot (high-tension = 2)
 * @param requiresMetalRiser  whether this string pulls hard enough that it needs
 *                            a metal riser to hold it. A wooden riser would flex
 *                            or split under it
 * @param overdrawShake      whether holding past full draw shakes the aim (flax)
 * @param dampSensitive      whether the string loses power in rain or water,
 *                           as sinew does (see {@link #DAMP_VELOCITY})
 */
public record BowStringStats(
        float velocityMultiplier,
        int durabilityCost,
        boolean requiresMetalRiser,
        boolean overdrawShake,
        boolean dampSensitive) {

    /** What a damp-sensitive string's velocity multiplier is scaled by while the archer is wet. */
    public static final float DAMP_VELOCITY = 0.8f;

    public BowStringStats(float velocityMultiplier, int durabilityCost, boolean requiresMetalRiser, boolean overdrawShake) {
        this(velocityMultiplier, durabilityCost, requiresMetalRiser, overdrawShake, false);
    }

    public BowStringStats(float velocityMultiplier, int durabilityCost, boolean requiresMetalRiser) {
        this(velocityMultiplier, durabilityCost, requiresMetalRiser, false, false);
    }

    /** The velocity multiplier for a shot by {@code shooter}, wet or dry. */
    public float velocityFor(net.minecraft.world.entity.Entity shooter) {
        return dampSensitive && shooter.isInWaterRainOrBubble() ? velocityMultiplier * DAMP_VELOCITY : velocityMultiplier;
    }

    public static final MapCodec<BowStringStats> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.FLOAT.optionalFieldOf("velocity_multiplier", 1.0f).forGetter(BowStringStats::velocityMultiplier),
            Codec.INT.optionalFieldOf("durability_cost", 1).forGetter(BowStringStats::durabilityCost),
            Codec.BOOL.optionalFieldOf("requires_metal_riser", false).forGetter(BowStringStats::requiresMetalRiser),
            Codec.BOOL.optionalFieldOf("overdraw_shake", false).forGetter(BowStringStats::overdrawShake),
            Codec.BOOL.optionalFieldOf("damp_sensitive", false).forGetter(BowStringStats::dampSensitive)
    ).apply(inst, BowStringStats::new));

    public static final Codec<BowStringStats> CODEC = MAP_CODEC.codec();
}
