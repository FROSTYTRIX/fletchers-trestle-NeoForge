package net.frostytrix.fletcherstrestle.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * How an arrow slit wears the block it's disguised as: its own faces, reskinned with the disguise's
 * textures and tints. Each loader's arrow slit model hands its quads through here.
 */
public final class ArrowSlitDisguise {
    private ArrowSlitDisguise() {
    }

    /** The slit's quads for one side, worn as {@code mimic}, or as itself when it has no disguise. */
    public static List<BakedQuad> quads(List<BakedQuad> slitQuads, @Nullable BlockState mimic, RandomSource rand) {
        if (mimic == null || mimic.isAir()) {
            // No disguise: still box-UV the placeholder onto its own texture so it
            // tiles like a real block (same fix as the disguised case).
            List<BakedQuad> placeholder = new ArrayList<>(slitQuads.size());
            for (BakedQuad q : slitQuads) {
                placeholder.add(reskin(q, q.getSprite(), q.getTintIndex()));
            }
            return placeholder;
        }
        BakedModel mimicModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(mimic);
        List<BakedQuad> out = new ArrayList<>(slitQuads.size());
        for (BakedQuad slitQuad : slitQuads) {
            List<BakedQuad> refs = mimicFaceQuads(mimicModel, mimic, slitQuad.getDirection(), rand);
            if (refs.isEmpty()) {
                out.add(reskin(slitQuad, mimicModel.getParticleIcon(), -1));
            } else {
                for (BakedQuad ref : refs) {
                    out.add(reskin(slitQuad, ref.getSprite(), ref.getTintIndex()));
                }
            }
        }
        return out;
    }

    /** All of the mimic's quads for one face (e.g. grass side = base + overlay). */
    private static List<BakedQuad> mimicFaceQuads(BakedModel model, BlockState mimic, @Nullable Direction dir, RandomSource rand) {
        if (dir != null) {
            List<BakedQuad> culled = model.getQuads(mimic, dir, rand);
            if (!culled.isEmpty()) return culled;
        }
        List<BakedQuad> general = model.getQuads(mimic, null, rand);
        if (dir != null) {
            List<BakedQuad> matching = new ArrayList<>();
            for (BakedQuad q : general) {
                if (q.getDirection() == dir) matching.add(q);
            }
            if (!matching.isEmpty()) return matching;
        }
        return general;
    }

    /**
     * Copies the slit quad's geometry but swaps its sprite/tint to the mimic's,
     * recomputing UVs from each vertex's position so the texture lines up like a
     * full block would (box / triplanar mapping, vanilla face convention).
     */
    public static BakedQuad reskin(BakedQuad slitQuad, TextureAtlasSprite target, int tintIndex) {
        int[] verts = slitQuad.getVertices().clone();
        int stride = verts.length / 4; // BLOCK format = 8 ints / vertex
        Direction dir = slitQuad.getDirection();
        float uSpan = target.getU1() - target.getU0();
        float vSpan = target.getV1() - target.getV0();
        for (int i = 0; i < 4; i++) {
            int o = i * stride;
            float x = Float.intBitsToFloat(verts[o]) * 16f;
            float y = Float.intBitsToFloat(verts[o + 1]) * 16f;
            float z = Float.intBitsToFloat(verts[o + 2]) * 16f;
            float u16;
            float v16;
            switch (dir) {
                case DOWN -> { u16 = x;        v16 = 16f - z; }
                case UP -> { u16 = x;          v16 = z; }
                case NORTH -> { u16 = 16f - x; v16 = 16f - y; }
                case SOUTH -> { u16 = x;       v16 = 16f - y; }
                case WEST -> { u16 = z;        v16 = 16f - y; }
                case EAST -> { u16 = 16f - z;  v16 = 16f - y; }
                case null, default -> { u16 = x; v16 = 16f - y; }
            }
            verts[o + 4] = Float.floatToRawIntBits(target.getU0() + (u16 / 16f) * uSpan);
            verts[o + 5] = Float.floatToRawIntBits(target.getV0() + (v16 / 16f) * vSpan);
        }
        return new BakedQuad(verts, tintIndex, dir, target, slitQuad.isShade());
    }
}
