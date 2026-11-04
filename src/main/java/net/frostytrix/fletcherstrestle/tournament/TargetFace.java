package net.frostytrix.fletcherstrestle.tournament;

import net.frostytrix.fletcherstrestle.block.custom.ArcheryTargetBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Where an arrow struck an archery target's face, and what that's worth.
 *
 * <p>The face is painted across the middle 12 of the block's 16 pixels, centred
 * on (0.5, 0.5): gold to 1 pixel from the centre, red to 2, blue to 3, black to
 * 4.5 and white out to the edge at 6. Each colour holds two scoring rings, as on
 * a real target face: 10 and 9 in the gold down to 2 and 1 in the white.</p>
 */
public final class TargetFace {
    private TargetFace() {
    }

    /** The outer edge of each ring, in pixels from the centre: ring 10 first, ring 1 last. */
    private static final float[] RING_EDGES = {0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.75f, 4.5f, 5.25f, 6.0f};

    /** The hit across the face as (u, v), each 0 to 1, read the way the face is seen from the front. */
    public static float[] uv(BlockState target, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        double x = hit.getLocation().x - pos.getX();
        double y = hit.getLocation().y - pos.getY();
        double z = hit.getLocation().z - pos.getZ();
        float u = switch (target.getValue(ArcheryTargetBlock.FACING)) {
            case NORTH -> (float) (1.0 - x);
            case SOUTH -> (float) x;
            case EAST -> (float) (1.0 - z);
            case WEST -> (float) z;
            default -> 0.5f;
        };
        float v = (float) (1.0 - y);
        return new float[]{Math.max(0.0f, Math.min(1.0f, u)), Math.max(0.0f, Math.min(1.0f, v))};
    }

    /** The ring a hit at (u, v) scores: 10 at the centre down to 1 at the edge, 0 off the face. */
    public static int ring(float u, float v) {
        float pixels = (float) Math.hypot(u - 0.5f, v - 0.5f) * 16.0f;
        for (int i = 0; i < RING_EDGES.length; i++) {
            if (pixels <= RING_EDGES[i]) {
                return 10 - i;
            }
        }
        return 0;
    }
}
