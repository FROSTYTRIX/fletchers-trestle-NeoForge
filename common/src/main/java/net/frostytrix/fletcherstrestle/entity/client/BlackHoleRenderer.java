package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.compat.iris.IrisCompat;
import net.frostytrix.fletcherstrestle.entity.custom.BlackHoleEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Draws the {@link BlackHoleEntity}: a black void, and around it the accretion disk as light bends it, ray-traced by
 * {@link BlackHoleOptics} into a texture every frame, so the far side of the disk shows over the top of the void and
 * under it. The picture only depends on where the camera stands, so it's laid on a flat ring of quads facing the
 * camera, each ring at the size the optics worked it out for.
 *
 * <p>With a shader pack the disk and the flares are held back and drawn after the world's lighting and fog (see
 * {@link #drawHeldBack}).</p>
 */
public class BlackHoleRenderer extends EntityRenderer<BlackHoleEntity> {

    private static final ResourceLocation VOID = FletcherTrestle.id("black_hole/void");
    private static final ResourceLocation FLARE = FletcherTrestle.id("black_hole/flare");
    private static final ResourceLocation FLARE_ADDITIVE = FletcherTrestle.id("black_hole/flare_additive");
    /** Each hole in view needs its own texture; this many are kept and handed round. */
    private static final int SLOTS = 4;
    private static final int SEGMENTS = 80;
    /** Orbital time per tick, in the optics' units: the disk's inner edge goes round in about three seconds. */
    private static final double ORBIT_PER_TICK = 1.5;
    /** Shader packs add the disk's light on top of the sky and bloom it: less of it reads the same. */
    private static final double SHADER_PACK_BRIGHTNESS = 0.75;
    /** The picture is redrawn at most this often while the view holds still (it still turns with the disk). */
    private static final long REDRAW_NANOS = 11_000_000L;

    /** Draws held back for {@link #drawHeldBack}, each with the transforms it was set up with. */
    private static final List<Runnable> HELD_BACK = new ArrayList<>();
    private static ByteBufferBuilder heldBackBuffer;

    private final BlackHoleOptics optics = new BlackHoleOptics();
    private final BlackHoleOptics.Frame frame = new BlackHoleOptics.Frame();
    private final int[] pixels = new int[BlackHoleOptics.WIDTH * BlackHoleOptics.HEIGHT];
    private final Picture[] pictures = new Picture[SLOTS];
    /** Texture rows the mesh has a ring of vertices at. */
    private final double[] rings;
    private final float[] cos = new float[SEGMENTS + 1];
    private final float[] sin = new float[SEGMENTS + 1];
    private boolean texturesReady;
    /** Whether a shader pack is drawing this frame: glowing things are then blended additively. */
    private boolean additive;

    private static final class Picture {
        final ResourceLocation id;
        final DynamicTexture texture;
        int entityId = -1;
        long lastUsed;
        /** What the texture was last drawn for. */
        boolean blank = true, straight;
        long drawnAt;
        double distance;
        float dx, dy, dz;

        Picture(ResourceLocation id, DynamicTexture texture) {
            this.id = id;
            this.texture = texture;
        }

        boolean stale(long now, Vector3f toCamera, double distance, boolean straight) {
            return blank || straight != this.straight || now - drawnAt >= REDRAW_NANOS
                    || Math.abs(distance - this.distance) > 0.002 * distance
                    || toCamera.x() * dx + toCamera.y() * dy + toCamera.z() * dz < 0.99995f;
        }

        void drawn(long now, Vector3f toCamera, double distance, boolean straight) {
            blank = false;
            drawnAt = now;
            this.distance = distance;
            this.straight = straight;
            dx = toCamera.x();
            dy = toCamera.y();
            dz = toCamera.z();
        }
    }

    public BlackHoleRenderer(EntityRendererProvider.Context context) {
        super(context);
        // Rings evenly spaced in texture rows, plus one wherever the row spacing changes, so the texture stays
        // where the optics put it between rings.
        TreeSet<Double> spacing = new TreeSet<>();
        for (int i = 0; i <= 36; i++) spacing.add(i / 36.0);
        for (double knot : BlackHoleOptics.knots()) spacing.add(knot);
        rings = spacing.stream().mapToDouble(Double::doubleValue).toArray();
        for (int c = 0; c <= SEGMENTS; c++) {
            double angle = 2 * Math.PI * c / SEGMENTS;
            cos[c] = (float) Math.cos(angle);
            sin[c] = (float) Math.sin(angle);
        }
    }

    @Override
    public void render(BlackHoleEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        prepareTextures();
        additive = IrisCompat.shaderPackInUse();
        float horizon = entity.horizonScale(partialTick);
        float age = entity.age() + partialTick;
        PoseStack.Pose last = pose.last();

        if (IrisCompat.renderingShadowPass()) {
            // Seen from the sun, for a shader pack's shadows: just the void, as a ball, so it casts a round shadow.
            if (horizon > 0.01f) sphere(last, buffers.getBuffer(RenderType.entitySolid(VOID)), horizon);
            return;
        }

        Vec3 eye = this.entityRenderDispatcher.camera.getPosition();
        Vec3 centre = entity.getPosition(partialTick);
        Vector3f toCamera = new Vector3f((float) (eye.x - centre.x), (float) (eye.y - centre.y), (float) (eye.z - centre.z));
        float distance = toCamera.length();
        if (distance < 0.05f) return;
        toCamera.div(distance);

        Vector3f axis = entity.diskAxis();
        Vector3f across = BlackHoleEntity.diskAcross(axis);
        Vector3f along = new Vector3f(axis).cross(across);
        // The picture's axes follow the disk, not the camera's roll, so the texture doesn't swim as the view turns.
        Vector3f right = new Vector3f(axis).cross(toCamera);
        if (right.lengthSquared() < 1.0e-4f) right = new Vector3f(across).cross(toCamera);
        right.normalize();
        Vector3f up = new Vector3f(toCamera).cross(right);
        Vector3f side = right;

        // Held back for a shader pack, to be drawn later the way entities are drawn now.
        PoseStack.Pose heldPose = additive ? copy(last) : null;
        List<Runnable> held = additive ? new ArrayList<>(2) : null;

        if (horizon > 0.01f) {
            double blocksPerM = horizon / BlackHoleOptics.SHADOW;
            double cameraM = distance / blocksPerM;
            // Closer than this the far-off camera the optics assume stops being a fair guess; draw it as seen
            // from there, at the right angular size.
            double opticsM = Math.max(cameraM, 1.6 * BlackHoleOptics.EXTENT);
            double planeScale = blocksPerM * cameraM / opticsM;

            // The void, a little behind the picture so the disk passing in front of it always wins the depth test.
            float sink = Math.max(0.05f, distance * 0.002f);
            float voidRadius = (float) (BlackHoleOptics.planeRadius(BlackHoleOptics.SHADOW, opticsM) * planeScale);
            disc(last, buffers.getBuffer(RenderType.entitySolid(VOID)), right, up, toCamera, voidRadius, -sink);

            Picture picture = pictureFor(entity.getId());
            frame.ox = toCamera.x();
            frame.oy = toCamera.y();
            frame.oz = toCamera.z();
            frame.distance = opticsM;
            frame.nx = axis.x();
            frame.ny = axis.y();
            frame.nz = axis.z();
            frame.ax = across.x();
            frame.ay = across.y();
            frame.az = across.z();
            frame.bx = along.x();
            frame.by = along.y();
            frame.bz = along.z();
            frame.rx = right.x();
            frame.ry = right.y();
            frame.rz = right.z();
            frame.ux = up.x();
            frame.uy = up.y();
            frame.uz = up.z();
            frame.time = orbitalTime(age);
            frame.brightness = brightness(age) * (additive ? SHADER_PACK_BRIGHTNESS : 1.0);
            frame.outerScale = outerScale(age);
            // Shader packs add their own bloom; ours on top would double it.
            frame.glow = additive ? 0.25 : 1.0;
            frame.straight = additive;
            long now = System.nanoTime();
            if (picture.stale(now, toCamera, opticsM, additive)) {
                optics.render(frame, pixels);
                upload(picture);
                picture.drawn(now, toCamera, opticsM, additive);
            }
            ResourceLocation texture = picture.id;
            if (held != null) {
                held.add(() -> {
                    drawNow(BlackHoleRenderTypes.shade(texture),
                            out -> lensedDisk(heldPose, out, side, up, toCamera, opticsM, planeScale, true));
                    drawNow(BlackHoleRenderTypes.light(texture),
                            out -> lensedDisk(heldPose, out, side, up, toCamera, opticsM, planeScale, false));
                });
            } else {
                lensedDisk(last, buffers.getBuffer(BlackHoleRenderTypes.light(texture)), right, up, toCamera,
                        opticsM, planeScale, false);
            }
        }

        if (hasFlares(age)) {
            float lift = Math.max(0.05f, distance * 0.002f);
            if (held != null) {
                held.add(() -> drawNow(BlackHoleRenderTypes.light(FLARE_ADDITIVE),
                        out -> flares(age, heldPose, out, side, up, toCamera, lift)));
            } else {
                flares(age, last, buffers.getBuffer(BlackHoleRenderTypes.light(FLARE)), right, up, toCamera, lift);
            }
        }
        if (held != null && !held.isEmpty()) hold(new Matrix4f(RenderSystem.getModelViewMatrix()), held);
        super.render(entity, yaw, partialTick, pose, buffers, packedLight);
    }

    // ---- Held back for shader packs ----

    /**
     * Draws what {@link #render} held back for a shader pack. Packs light and fog the world after drawing its
     * entities, and would fog the disk's light as if it lay on whatever is behind it (a hard line where the land
     * meets the sky); they also only let glowing things add light, never hide what's behind them. Drawn after all
     * that, the disk is left alone and its gas can darken the sky, as it does without shaders. Each loader calls
     * this once a frame, after translucent blocks.
     */
    public static void drawHeldBack() {
        if (HELD_BACK.isEmpty() || IrisCompat.renderingShadowPass()) return;
        try {
            for (Runnable draw : HELD_BACK) draw.run();
        } finally {
            HELD_BACK.clear();
        }
    }

    private static void hold(Matrix4f modelView, List<Runnable> draws) {
        // Nothing should pile up if a frame never gets round to drawing them.
        if (HELD_BACK.size() > 64) HELD_BACK.clear();
        HELD_BACK.add(() -> {
            Matrix4fStack stack = RenderSystem.getModelViewStack();
            stack.pushMatrix();
            stack.set(modelView);
            RenderSystem.applyModelViewMatrix();
            try {
                for (Runnable draw : draws) draw.run();
            } finally {
                stack.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        });
    }

    private static void drawNow(RenderType type, Consumer<VertexConsumer> geometry) {
        if (heldBackBuffer == null) heldBackBuffer = new ByteBufferBuilder(1 << 16);
        BufferBuilder builder = new BufferBuilder(heldBackBuffer, type.mode(), type.format());
        geometry.accept(builder);
        MeshData mesh = builder.build();
        if (mesh != null) type.draw(mesh);
    }

    private static PoseStack.Pose copy(PoseStack.Pose pose) {
        PoseStack stack = new PoseStack();
        stack.last().pose().set(pose.pose());
        stack.last().normal().set(pose.normal());
        return stack.last();
    }

    // ---- Timeline ----

    private static double orbitalTime(float age) {
        float pullEnd = BlackHoleEntity.PULL_END;
        float span = BlackHoleEntity.COLLAPSE_END - pullEnd;
        double extra = 0.0;
        if (age > pullEnd) {
            // Spinning up as it collapses: 1 + 5c² times as fast, then six times as fast in the flash.
            double c = Math.min(1.0, (age - pullEnd) / span);
            extra = span * 5.0 * c * c * c / 3.0;
            if (age > BlackHoleEntity.COLLAPSE_END) extra += (age - BlackHoleEntity.COLLAPSE_END) * 5.0;
        }
        return (age + extra) * ORBIT_PER_TICK;
    }

    private static float brightness(float age) {
        if (age < BlackHoleEntity.GROW_END) return smooth((age - 2f) / (BlackHoleEntity.GROW_END - 2f));
        if (age < BlackHoleEntity.PULL_END) return 1f;
        if (age < BlackHoleEntity.COLLAPSE_END) {
            float c = (age - BlackHoleEntity.PULL_END) / (BlackHoleEntity.COLLAPSE_END - BlackHoleEntity.PULL_END);
            return 1f + 1.3f * c * c;
        }
        float f = Mth.clamp((age - BlackHoleEntity.COLLAPSE_END)
                / (BlackHoleEntity.FLASH_END - BlackHoleEntity.COLLAPSE_END), 0f, 1f);
        return 2.3f * (1f - f) * (1f - f);
    }

    /** The disk falls inwards during the collapse. */
    private static float outerScale(float age) {
        float c = Mth.clamp((age - BlackHoleEntity.PULL_END)
                / (BlackHoleEntity.COLLAPSE_END - BlackHoleEntity.PULL_END), 0f, 1f);
        return 1f - 0.5f * c * c;
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    // ---- Textures ----

    private void prepareTextures() {
        if (texturesReady) return;
        texturesReady = true;
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        NativeImage black = new NativeImage(4, 4, false);
        black.fillRect(0, 0, 4, 4, 0xFF000000);
        textures.register(VOID, new DynamicTexture(black));
        // A soft band across the texture's height: rings use all of it, filled glows the outer half.
        NativeImage flare = new NativeImage(4, 64, false);
        for (int y = 0; y < 64; y++) {
            double v = (y + 0.5) / 64.0 - 0.5;
            double p = Math.exp(-v * v / (0.16 * 0.16));
            int c = (int) Math.round(255 * p), a = (int) Math.round(255 * p * 0.2);
            flare.fillRect(0, y, 4, 1, a << 24 | c << 16 | c << 8 | c);
        }
        textures.register(FLARE, new DynamicTexture(flare));
        // The same band for additive blending: full white, its strength in alpha.
        NativeImage flareAdditive = new NativeImage(4, 64, false);
        for (int y = 0; y < 64; y++) {
            double v = (y + 0.5) / 64.0 - 0.5;
            int a = (int) Math.round(255 * Math.exp(-v * v / (0.16 * 0.16)));
            flareAdditive.fillRect(0, y, 4, 1, a << 24 | 0xFFFFFF);
        }
        textures.register(FLARE_ADDITIVE, new DynamicTexture(flareAdditive));
        for (int i = 0; i < SLOTS; i++) {
            ResourceLocation id = FletcherTrestle.id("black_hole/disk_" + i);
            DynamicTexture texture = new DynamicTexture(BlackHoleOptics.WIDTH, BlackHoleOptics.HEIGHT, true);
            textures.register(id, texture);
            pictures[i] = new Picture(id, texture);
        }
    }

    private Picture pictureFor(int entityId) {
        long now = Util.getMillis();
        Picture idle = null, oldest = null;
        for (Picture picture : pictures) {
            if (picture.entityId == entityId) {
                picture.lastUsed = now;
                return picture;
            }
            if (idle == null && now - picture.lastUsed > 2000) idle = picture;
            if (oldest == null || picture.lastUsed < oldest.lastUsed) oldest = picture;
        }
        Picture picture = idle != null ? idle : oldest;
        picture.entityId = entityId;
        picture.lastUsed = now;
        picture.blank = true;
        return picture;
    }

    private void upload(Picture picture) {
        NativeImage image = picture.texture.getPixels();
        if (image == null) return;
        int i = 0;
        for (int y = 0; y < BlackHoleOptics.HEIGHT; y++) {
            for (int x = 0; x < BlackHoleOptics.WIDTH; x++) image.setPixelRGBA(x, y, pixels[i++]);
        }
        picture.texture.upload();
    }

    // ---- Geometry ----

    /** The picture on its rings; {@code shade} draws it black, for {@link BlackHoleRenderTypes#shade}. */
    private void lensedDisk(PoseStack.Pose pose, VertexConsumer out, Vector3f right, Vector3f up, Vector3f toCamera,
                            double opticsM, double planeScale, boolean shade) {
        float[] radius = new float[rings.length];
        for (int i = 0; i < rings.length; i++) {
            radius[i] = (float) (BlackHoleOptics.planeRadius(BlackHoleOptics.bAt(rings[i]), opticsM) * planeScale);
        }
        float colour = shade ? 0f : 1f;
        for (int i = 0; i + 1 < rings.length; i++) {
            float r0 = radius[i], r1 = radius[i + 1];
            float v0 = (float) rings[i], v1 = (float) rings[i + 1];
            for (int c = 0; c < SEGMENTS; c++) {
                float u0 = (float) c / SEGMENTS, u1 = (float) (c + 1) / SEGMENTS;
                vertex(out, pose, right, up, toCamera, r0 * cos[c], r0 * sin[c], 0f, u0, v0, colour, colour, colour, 1f);
                vertex(out, pose, right, up, toCamera, r1 * cos[c], r1 * sin[c], 0f, u0, v1, colour, colour, colour, 1f);
                vertex(out, pose, right, up, toCamera, r1 * cos[c + 1], r1 * sin[c + 1], 0f, u1, v1, colour, colour, colour, 1f);
                vertex(out, pose, right, up, toCamera, r0 * cos[c + 1], r0 * sin[c + 1], 0f, u1, v0, colour, colour, colour, 1f);
            }
        }
    }

    /** A flat disc facing the camera, {@code lift} blocks towards it. */
    private void disc(PoseStack.Pose pose, VertexConsumer out, Vector3f right, Vector3f up, Vector3f toCamera,
                      float radius, float lift) {
        for (int c = 0; c < SEGMENTS; c++) {
            vertex(out, pose, right, up, toCamera, 0f, 0f, lift, 0.5f, 0.5f, 1f, 1f, 1f, 1f);
            vertex(out, pose, right, up, toCamera, radius * cos[c], radius * sin[c], lift, 0.5f, 0.5f, 1f, 1f, 1f, 1f);
            vertex(out, pose, right, up, toCamera, radius * cos[c + 1], radius * sin[c + 1], lift, 0.5f, 0.5f, 1f, 1f, 1f, 1f);
            vertex(out, pose, right, up, toCamera, radius * cos[c + 1], radius * sin[c + 1], lift, 0.5f, 0.5f, 1f, 1f, 1f, 1f);
        }
    }

    /** A flat ring of {@link #FLARE}'s band, from v0 at the inner edge to v1 at the outer one, tinted. */
    private void band(PoseStack.Pose pose, VertexConsumer out, Vector3f right, Vector3f up, Vector3f toCamera,
                      float inner, float outer, float v0, float v1, float lift, float red, float green, float blue) {
        for (int c = 0; c < SEGMENTS; c++) {
            tinted(out, pose, right, up, toCamera, inner * cos[c], inner * sin[c], lift, 0.5f, v0, red, green, blue);
            tinted(out, pose, right, up, toCamera, outer * cos[c], outer * sin[c], lift, 0.5f, v1, red, green, blue);
            tinted(out, pose, right, up, toCamera, outer * cos[c + 1], outer * sin[c + 1], lift, 0.5f, v1, red, green, blue);
            tinted(out, pose, right, up, toCamera, inner * cos[c + 1], inner * sin[c + 1], lift, 0.5f, v0, red, green, blue);
        }
    }

    private static boolean hasFlares(float age) {
        return age < BlackHoleEntity.TELEGRAPH_END || age >= BlackHoleEntity.COLLAPSE_END;
    }

    /** The implosion that announces the hole, and the flash and shockwave it ends in. */
    private void flares(float age, PoseStack.Pose pose, VertexConsumer out, Vector3f right, Vector3f up,
                        Vector3f toCamera, float lift) {
        float size = BlackHoleEntity.MAX_RADIUS;
        if (age < BlackHoleEntity.TELEGRAPH_END) {
            float t = age / BlackHoleEntity.TELEGRAPH_END;
            float radius = size * (4.2f - 3.2f * t * t);
            float width = size * (0.9f - 0.5f * t);
            float strength = Mth.sin(Mth.PI * Math.min(1f, t * 1.15f));
            band(pose, out, right, up, toCamera, radius - width / 2, radius + width / 2, 0f, 1f, lift,
                    strength, strength * 0.82f, strength * 0.58f);
        } else if (age >= BlackHoleEntity.COLLAPSE_END) {
            float f = Mth.clamp((age - BlackHoleEntity.COLLAPSE_END)
                    / (BlackHoleEntity.FLASH_END - BlackHoleEntity.COLLAPSE_END), 0f, 1f);
            float glow = (1f - f) * (1f - f);
            float glowRadius = size * (1.6f + 3.2f * f);
            band(pose, out, right, up, toCamera, 0f, glowRadius, 0.5f, 1f, lift * 2, glow, glow * 0.93f, glow * 0.82f);
            band(pose, out, right, up, toCamera, 0f, glowRadius * 0.55f, 0.5f, 1f, lift * 2, glow, glow, glow);
            float shock = 1f - f;
            float radius = size * (1f + 7f * f), width = size * (0.4f + 0.8f * f);
            band(pose, out, right, up, toCamera, radius - width / 2, radius + width / 2, 0f, 1f, lift * 2,
                    shock * 0.8f, shock * 0.88f, shock);
        }
    }

    /** The void as a ball, for a shader pack's shadow map. */
    private static void sphere(PoseStack.Pose pose, VertexConsumer out, float radius) {
        int stacks = 10, slices = 16;
        for (int i = 0; i < stacks; i++) {
            double t0 = Math.PI * i / stacks, t1 = Math.PI * (i + 1) / stacks;
            for (int j = 0; j < slices; j++) {
                double p0 = 2 * Math.PI * j / slices, p1 = 2 * Math.PI * (j + 1) / slices;
                spherePoint(out, pose, radius, t0, p0);
                spherePoint(out, pose, radius, t1, p0);
                spherePoint(out, pose, radius, t1, p1);
                spherePoint(out, pose, radius, t0, p1);
            }
        }
    }

    private static void spherePoint(VertexConsumer out, PoseStack.Pose pose, float radius, double theta, double phi) {
        float x = (float) (Math.sin(theta) * Math.cos(phi)), y = (float) Math.cos(theta), z = (float) (Math.sin(theta) * Math.sin(phi));
        out.addVertex(pose, x * radius, y * radius, z * radius).setColor(0, 0, 0, 255).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, x, y, z);
    }

    /**
     * A vertex of glowing light, tinted. Premultiplied, the tint scales the light and the cover alike; additive, the
     * colour goes at full strength and alpha says how much of it to add.
     */
    private void tinted(VertexConsumer out, PoseStack.Pose pose, Vector3f right, Vector3f up, Vector3f toCamera,
                        float x, float y, float lift, float u, float v, float red, float green, float blue) {
        float alpha = Math.max(red, Math.max(green, blue));
        if (additive && alpha > 0f) {
            red /= alpha;
            green /= alpha;
            blue /= alpha;
        }
        vertex(out, pose, right, up, toCamera, x, y, lift, u, v, red, green, blue, alpha);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vector3f right, Vector3f up, Vector3f toCamera,
                               float x, float y, float lift, float u, float v,
                               float red, float green, float blue, float alpha) {
        out.addVertex(pose,
                        right.x() * x + up.x() * y + toCamera.x() * lift,
                        right.y() * x + up.y() * y + toCamera.y() * lift,
                        right.z() * x + up.z() * y + toCamera.z() * lift)
                .setColor(Mth.clamp(red, 0f, 1f), Mth.clamp(green, 0f, 1f), Mth.clamp(blue, 0f, 1f), Mth.clamp(alpha, 0f, 1f))
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, toCamera.x(), toCamera.y(), toCamera.z());
    }

    @Override
    public ResourceLocation getTextureLocation(BlackHoleEntity entity) {
        return VOID;
    }
}
