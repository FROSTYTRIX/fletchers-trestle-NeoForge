package net.frostytrix.fletcherstrestle.client.model;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The quiver's item model, drawn like an open bundle: the quiver's back, then the
 * selected arrow turned end for end so its fletching sticks out of the mouth,
 * then the quiver's front over its shaft.
 *
 * <p>The quiver's own model is plain {@code item/generated}, and the game bakes
 * each layer with its index as the tint index: that is how the layers are told
 * apart here. Layers 0 and 1 are the back and front as painted, drawn while the
 * quiver is undyed. Once it is dyed, layers 2 and 3 (the same leather in
 * greyscale) take their place, tinted by the dye, with layer 4, the metal
 * fittings, over the front. The arrow is whatever model the game resolves for
 * the arrow itself, so a modular arrow shows its real head, shaft and coloured
 * fletching.</p>
 *
 * <p>Because it is the item model, the arrow shows everywhere the quiver does:
 * inventory, hand, item frames and the player's back.</p>
 */
public class QuiverBakedModel implements BakedModel {

    /** One pixel in block units, the unit the sprite is laid out in. */
    private static final float PIXEL = 1 / 16.0f;

    /**
     * Slides the turned arrow across the sprite, in pixels: positive X is right,
     * positive Y is up. At zero it sits exactly where the arrow sprite draws it,
     * rotated 180 degrees about the centre.
     */
    private static final float ARROW_SHIFT_X = 1.0f;
    private static final float ARROW_SHIFT_Y = 0.0f;

    /**
     * The arrow is only drawn in the sprite's top-right corner, from these
     * bounds up, in block units: where it comes out of the mouth. Inside the
     * tube the front covers it anyway, but an arrow is longer than a quiver, so
     * without this its head pokes out of the bottom, along with a tipped arrow's
     * potion drips around the head.
     */
    private static final float ARROW_MIN_X = 9 / 16.0f;
    private static final float ARROW_MIN_Y = 9 / 16.0f;

    /**
     * Depth steps that keep the three layers out of each other's plane, in block
     * units, positive toward the viewer: the back stays put, the arrow sits just
     * in front of it, the front just in front of the arrow.
     */
    private static final float ARROW_DEPTH = 0.001f;
    private static final float FRONT_DEPTH = 0.002f;
    /**
     * The metal fittings go on both faces of a dyed quiver: just in front of the
     * front, and just behind the back. The dyed leather has holes where the metal
     * is, and seen from behind (as on a player's back) the layers stack the other
     * way round, so fittings on the front alone would let the arrow show through.
     */
    private static final float DETAIL_DEPTH = 0.003f;
    private static final float BACK_DETAIL_DEPTH = -0.001f;

    /** The quiver model's layers, by index; see ModItemModelProvider. */
    private static final int BACK = 0;
    private static final int FRONT = 1;
    private static final int BACK_DYE = 2;
    private static final int FRONT_DYE = 3;
    private static final int DETAIL = 4;

    /** The tint index the dyed leather is drawn with: clear of the arrow's own, 0 to 3. */
    public static final int DYE_TINT = 16;

    private final BakedModel quiver;
    private final BakedModel empty;
    private final BakedModel emptyDyed;
    private final ItemOverrides overrides = new ArrowOverrides();
    // Keyed by the arrow's model instance, so every modular arrow assembly gets
    // its own entry and a resource reload simply lets the old ones go. One cache
    // for undyed quivers, one for dyed.
    private final Cache<BakedModel, BakedModel> withArrow = CacheBuilder.newBuilder()
            .weakKeys()
            .maximumSize(256)
            .build();
    private final Cache<BakedModel, BakedModel> withArrowDyed = CacheBuilder.newBuilder()
            .weakKeys()
            .maximumSize(256)
            .build();

    public QuiverBakedModel(BakedModel quiver) {
        this.quiver = quiver;
        this.empty = new Layered(quiver, null, false);
        this.emptyDyed = new Layered(quiver, null, true);
    }

    private class ArrowOverrides extends ItemOverrides {
        @Override
        public @Nullable BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                            @Nullable LivingEntity entity, int seed) {
            boolean dyed = stack.has(DataComponents.DYED_COLOR);
            ItemStack arrow = ModularQuiverItem.selectedArrows(stack);
            if (arrow.isEmpty()) {
                return dyed ? emptyDyed : empty;
            }
            BakedModel arrowModel = Minecraft.getInstance().getItemRenderer().getModel(arrow, level, entity, seed);
            Cache<BakedModel, BakedModel> cache = dyed ? withArrowDyed : withArrow;
            BakedModel layered = cache.getIfPresent(arrowModel);
            if (layered == null) {
                layered = new Layered(quiver, arrowModel, dyed);
                cache.put(arrowModel, layered);
            }
            return layered;
        }
    }

    /** The finished stack of quads, built once per arrow model. */
    private static final class Layered implements BakedModel {
        private final BakedModel quiver;
        /** Quads per side, {@link Direction#values()} order, unculled last. */
        private final List<List<BakedQuad>> quads = new ArrayList<>();

        Layered(BakedModel quiver, @Nullable BakedModel arrow, boolean dyed) {
            this.quiver = quiver;
            RandomSource random = RandomSource.create();
            for (int i = 0; i <= Direction.values().length; i++) {
                Direction side = i < Direction.values().length ? Direction.values()[i] : null;
                List<BakedQuad> layer = new ArrayList<>();
                List<BakedQuad> front = new ArrayList<>();
                random.setSeed(42L);
                for (BakedQuad quad : quiver.getQuads(null, side, random)) {
                    // Only the dyed leather is tinted; every other tint index the
                    // quiver's item colour hands to the arrow.
                    switch (quad.getTintIndex()) {
                        case BACK -> { if (!dyed) layer.add(moved(quad, 0.0f, -1)); }
                        case FRONT -> { if (!dyed) front.add(moved(quad, FRONT_DEPTH, -1)); }
                        case BACK_DYE -> { if (dyed) layer.add(moved(quad, 0.0f, DYE_TINT)); }
                        case FRONT_DYE -> { if (dyed) front.add(moved(quad, FRONT_DEPTH, DYE_TINT)); }
                        case DETAIL -> {
                            if (dyed) {
                                front.add(moved(quad, DETAIL_DEPTH, -1));
                                layer.add(moved(quad, BACK_DETAIL_DEPTH, -1));
                            }
                        }
                        default -> { }
                    }
                }
                if (arrow != null) {
                    random.setSeed(42L);
                    for (BakedQuad quad : arrow.getQuads(null, side, random)) {
                        BakedQuad kept = cropped(turned(quad));
                        if (kept != null) {
                            layer.add(kept);
                        }
                    }
                }
                layer.addAll(front);
                quads.add(List.copyOf(layer));
            }
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return quads.get(side == null ? Direction.values().length : side.ordinal());
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            return quiver.getRenderTypes(stack, fabulous);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return quiver.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return quiver.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return quiver.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return quiver.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return quiver.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }

    /** A quiver quad, pushed forward by {@code dz} and given the tint index {@code tint} (-1 for none). */
    private static BakedQuad moved(BakedQuad quad, float dz, int tint) {
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int at = i * stride + 2;
            vertices[at] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[at]) + dz);
        }
        return new BakedQuad(vertices, tint, quad.getDirection(), quad.getSprite(), quad.isShade(),
                quad.hasAmbientOcclusion());
    }

    /**
     * An arrow quad turned half a turn about the sprite's centre, (x, y) to
     * (1 - x, 1 - y), and set just in front of the quiver's back. A rotation
     * keeps the winding, so only the positions, the normals and the facing move.
     * The tint index is kept: the quiver's item colour hands it to the arrow.
     */
    private static BakedQuad turned(BakedQuad quad) {
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int at = i * stride;
            vertices[at] = Float.floatToRawIntBits(1.0f - Float.intBitsToFloat(vertices[at]) + ARROW_SHIFT_X * PIXEL);
            vertices[at + 1] = Float.floatToRawIntBits(1.0f - Float.intBitsToFloat(vertices[at + 1]) + ARROW_SHIFT_Y * PIXEL);
            vertices[at + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[at + 2]) + ARROW_DEPTH);
            // The packed normal is the last int of a vertex in the block format.
            vertices[at + stride - 1] = turnPackedNormal(vertices[at + stride - 1]);
        }
        return new BakedQuad(vertices, quad.getTintIndex(), turn(quad.getDirection()), quad.getSprite(),
                quad.isShade(), quad.hasAmbientOcclusion());
    }

    /**
     * The part of a turned arrow quad inside the corner it shows in (see
     * {@link #ARROW_MIN_X}), or null if none of it is.
     *
     * <p>An item model is two flat faces the size of the sprite plus edge quads
     * around its pixels. The flat faces are cut down to the corner. An edge quad
     * belongs to the pixel behind it (an east edge to the pixel on its west), so
     * it is dropped when that pixel is cut: otherwise a cut pixel's edge, lying
     * right on the line, still shows from the side. An edge running across the
     * line is cut along its length.</p>
     */
    private static @Nullable BakedQuad cropped(BakedQuad quad) {
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        // Positions, then texture coordinates two ints after the colour, in the block format.
        float[][] position = new float[4][3];
        float[] u = new float[4];
        float[] v = new float[4];
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            for (int axis = 0; axis < 3; axis++) {
                position[i][axis] = Float.intBitsToFloat(vertices[i * stride + axis]);
            }
            u[i] = Float.intBitsToFloat(vertices[i * stride + 4]);
            v[i] = Float.intBitsToFloat(vertices[i * stride + 5]);
            minX = Math.min(minX, position[i][0]);
            maxX = Math.max(maxX, position[i][0]);
            minY = Math.min(minY, position[i][1]);
            maxY = Math.max(maxY, position[i][1]);
        }

        Direction direction = quad.getDirection();
        boolean cutX = true;
        boolean cutY = true;
        // The two axes the quad lies across, for its texture coordinates.
        int first = 0;
        int second = 1;
        switch (direction.getAxis()) {
            case X -> {
                if (position[0][0] - direction.getStepX() * PIXEL / 2 < ARROW_MIN_X) return null;
                cutX = false;
                first = 1;
                second = 2;
            }
            case Y -> {
                if (position[0][1] - direction.getStepY() * PIXEL / 2 < ARROW_MIN_Y) return null;
                cutY = false;
                first = 0;
                second = 2;
            }
            case Z -> { }
        }
        if ((!cutX || minX >= ARROW_MIN_X) && (!cutY || minY >= ARROW_MIN_Y)) return quad;
        if ((cutX && maxX <= ARROW_MIN_X) || (cutY && maxY <= ARROW_MIN_Y)) return null;

        // A quad is a flat rectangle with its texture laid on linearly, so each
        // texture coordinate is a*p + b*q + c over the two axes it lies across,
        // solved here from three corners.
        float p1 = position[1][first] - position[0][first], q1 = position[1][second] - position[0][second];
        float p2 = position[2][first] - position[0][first], q2 = position[2][second] - position[0][second];
        float det = p1 * q2 - p2 * q1;
        if (Math.abs(det) < 1e-9f) return quad;
        float au = ((u[1] - u[0]) * q2 - (u[2] - u[0]) * q1) / det;
        float bu = (p1 * (u[2] - u[0]) - p2 * (u[1] - u[0])) / det;
        float av = ((v[1] - v[0]) * q2 - (v[2] - v[0]) * q1) / det;
        float bv = (p1 * (v[2] - v[0]) - p2 * (v[1] - v[0])) / det;
        for (int i = 0; i < 4; i++) {
            float[] moved = position[i].clone();
            if (cutX) moved[0] = Math.max(moved[0], ARROW_MIN_X);
            if (cutY) moved[1] = Math.max(moved[1], ARROW_MIN_Y);
            float dp = moved[first] - position[i][first];
            float dq = moved[second] - position[i][second];
            vertices[i * stride] = Float.floatToRawIntBits(moved[0]);
            vertices[i * stride + 1] = Float.floatToRawIntBits(moved[1]);
            vertices[i * stride + 4] = Float.floatToRawIntBits(u[i] + au * dp + bu * dq);
            vertices[i * stride + 5] = Float.floatToRawIntBits(v[i] + av * dp + bv * dq);
        }
        return new BakedQuad(vertices, quad.getTintIndex(), direction, quad.getSprite(),
                quad.isShade(), quad.hasAmbientOcclusion());
    }

    /** Negates x and y of a normal packed as three signed bytes. */
    private static int turnPackedNormal(int packed) {
        int nx = (byte) (packed & 0xFF);
        int ny = (byte) ((packed >> 8) & 0xFF);
        return (packed & 0xFFFF0000) | ((-ny & 0xFF) << 8) | (-nx & 0xFF);
    }

    private static Direction turn(Direction direction) {
        return switch (direction) {
            case EAST -> Direction.WEST;
            case WEST -> Direction.EAST;
            case UP -> Direction.DOWN;
            case DOWN -> Direction.UP;
            case NORTH, SOUTH -> direction;
        };
    }

    // The bare model, before an override picks the arrow: an empty quiver.

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return empty.getQuads(state, side, random);
    }

    @Override
    public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
        return quiver.getRenderTypes(stack, fabulous);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return quiver.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return quiver.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return quiver.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return quiver.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return quiver.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }
}
