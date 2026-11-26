package net.frostytrix.fletcherstrestle.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Hearts over the mobs in a showcase shot, and each hit's damage rising off them in hearts, so a video
 * shows what an arrow did. Development only: the director switches it on with
 * {@code health on [<scale>] [<entity type>...]} (no types: every mob near the camera) and off with
 * {@code health off}; otherwise it draws nothing.
 */
public final class ShowcaseHealth {

    public static final ResourceLocation LAYER = FletcherTrestle.id("showcase_health");

    private static final ResourceLocation CONTAINER = ResourceLocation.withDefaultNamespace("hud/heart/container");
    private static final ResourceLocation FULL = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation HALF = ResourceLocation.withDefaultNamespace("hud/heart/half");
    private static final ResourceLocation FULL_LOST = ResourceLocation.withDefaultNamespace("hud/heart/full_blinking");
    private static final ResourceLocation HALF_LOST = ResourceLocation.withDefaultNamespace("hud/heart/half_blinking");
    /** Mobs further than this from the camera get no hearts. */
    private static final double RANGE = 48.0;
    /** Ticks the hearts a hit took stay white. */
    private static final int FLASH_TICKS = 12;
    /** Ticks a damage number rises before it's gone, and the last ones it spends fading. */
    private static final int POP_TICKS = 30;
    private static final int POP_FADE = 8;
    /** More health than this draws as a bar: hearts would need more than two rows. */
    private static final float MAX_HEARTS_HEALTH = 40.0F;
    /** Where the hearts sit, in GUI pixels above the top of the mob's head. */
    private static final float HEART_LIFT = 4.0F;
    /** How big a damage number is next to the hearts, and how far it rises (GUI pixels, before scaling). */
    private static final float POP_SIZE = 1.5F;
    private static final float POP_RISE = 26.0F;

    private static boolean on;
    private static float scale = 1.0F;
    private static final Set<EntityType<?>> types = new HashSet<>();
    private static final Map<Integer, Track> tracks = new HashMap<>();
    private static final List<Pop> pops = new ArrayList<>();
    private static final Matrix4f projection = new Matrix4f();
    private static final Matrix4f view = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static boolean viewKnown;

    private ShowcaseHealth() {
    }

    /** The health one mob's hearts last showed, and the health before its latest hit while that hit is still white. */
    private static final class Track {
        float health;
        float before;
        int flash;
        int hits;

        Track(float health) {
            this.health = health;
            this.before = health;
        }
    }

    /** A hit's damage (or a heal), in hearts, rising from the top of the mob's head where it was. */
    private static final class Pop {
        final float hearts;
        final Vec3 at;
        final int rows;
        final int side;
        int age;

        Pop(float hearts, Vec3 at, int rows, int side) {
            this.hearts = hearts;
            this.at = at;
            this.rows = rows;
            this.side = side;
        }
    }

    /** {@code on [<scale>] [<entity type>...]} or {@code off}. */
    public static void set(String[] words) {
        on = words.length > 0 && words[0].equals("on");
        types.clear();
        tracks.clear();
        pops.clear();
        viewKnown = false;
        scale = 1.0F;
        for (int i = 1; i < words.length; i++) {
            try {
                scale = Float.parseFloat(words[i]);
                continue;
            } catch (NumberFormatException notScale) {
                // an entity type, then
            }
            ResourceLocation id = ResourceLocation.tryParse(words[i]);
            if (id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                types.add(BuiltInRegistries.ENTITY_TYPE.get(id));
            } else {
                FletcherTrestle.LOGGER.warn("[showcase] health: no entity type {}", words[i]);
            }
        }
    }

    private static boolean shows(Entity entity, Vec3 from) {
        return entity instanceof Mob && !entity.isRemoved() && (types.isEmpty() || types.contains(entity.getType()))
                && entity.distanceToSqr(from) < RANGE * RANGE;
    }

    /** Each client tick while the director runs: notes every mob's hits and heals. */
    public static void tick(Minecraft minecraft) {
        if (!on) return;
        pops.removeIf(pop -> ++pop.age >= POP_TICKS);
        if (minecraft.level == null) {
            tracks.clear();
            return;
        }
        Vec3 from = minecraft.gameRenderer.getMainCamera().getPosition();
        Set<Integer> seen = new HashSet<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!shows(entity, from)) continue;
            LivingEntity living = (LivingEntity) entity;
            seen.add(entity.getId());
            float health = Math.max(0.0F, living.getHealth());
            Track track = tracks.get(entity.getId());
            if (track == null) {
                tracks.put(entity.getId(), new Track(health));
                continue;
            }
            if (track.flash > 0 && --track.flash == 0) track.before = track.health;
            float change = health - track.health;
            if (Math.abs(change) < 0.05F) continue;
            if (change < 0.0F) {
                if (track.flash <= 0) track.before = track.health;
                track.flash = FLASH_TICKS;
            }
            // one after another, so a bleed's ticks don't pile up on the hit's number
            int side = new int[]{0, 1, -1}[track.hits++ % 3];
            Vec3 top = entity.position().add(0.0, entity.getBbHeight(), 0.0);
            // counted in the half hearts the row shows, so the number always matches the hearts it took;
            // a change too small to move the row still shows as half a heart
            float hearts = (shown(health) - shown(track.health)) / 2.0F;
            if (hearts == 0.0F) hearts = Math.copySign(Math.max(0.5F, Math.round(Math.abs(change)) / 2.0F), change);
            pops.add(new Pop(hearts, top, rows(living), side));
            track.health = health;
        }
        tracks.keySet().retainAll(seen);
    }

    /** Once a frame, while the world's camera transforms are still set up: the GUI layer projects with them. */
    public static void captureView(Minecraft minecraft) {
        if (!on) return;
        projection.set(RenderSystem.getProjectionMatrix());
        view.set(RenderSystem.getModelViewMatrix());
        camera = minecraft.gameRenderer.getMainCamera().getPosition();
        viewKnown = true;
    }

    /** Rows of hearts a mob's health takes, or 1 for the bar of a mob with more. */
    private static int rows(LivingEntity living) {
        float max = living.getMaxHealth();
        return max > MAX_HEARTS_HEALTH ? 2 : Mth.ceil(Mth.ceil(max / 2.0F) / 10.0F);
    }

    /** Where a point of the world is on the GUI, or null when it's behind the camera. */
    @Nullable
    private static float[] project(Vec3 point, GuiGraphics graphics) {
        Vector4f p = new Vector4f((float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z), 1.0F);
        view.transform(p);
        projection.transform(p);
        if (p.w() <= 0.05F) return null;
        return new float[]{
                (p.x() / p.w() * 0.5F + 0.5F) * graphics.guiWidth(),
                (0.5F - p.y() / p.w() * 0.5F) * graphics.guiHeight()};
    }

    /** The GUI layer. */
    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (!on || !viewKnown) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            Track track = tracks.get(entity.getId());
            if (track == null || !(entity instanceof LivingEntity living)) continue;
            float[] at = project(entity.getPosition(partial).add(0.0, entity.getBbHeight(), 0.0), graphics);
            if (at == null) continue;
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(at[0], at[1] - HEART_LIFT * scale, 0.0F);
            pose.scale(scale, scale, 1.0F);
            if (living.getMaxHealth() > MAX_HEARTS_HEALTH) {
                bar(graphics, minecraft.font, living, track);
            } else {
                hearts(graphics, living, track);
            }
            pose.popPose();
        }
        for (Pop pop : pops) {
            float[] at = project(pop.at, graphics);
            if (at != null) number(graphics, minecraft.font, pop, at, pop.age + partial);
        }
    }

    /**
     * A row of hearts per 20 health, centred on the GUI origin and standing on it, like the player's own.
     * Health rounds to the nearest half heart (the player's hearts round up), so the hearts a hit takes
     * match the number that rises off it; a mob that's still alive keeps at least half a heart.
     */
    private static void hearts(GuiGraphics graphics, LivingEntity living, Track track) {
        int max = Mth.ceil(living.getMaxHealth() / 2.0F);
        int health = shown(living.getHealth());
        int before = track.flash > 0 ? Math.max(shown(track.before), health) : health;
        int width = Math.min(max, 10) * 8 + 1;
        for (int i = 0; i < max; i++) {
            int x = -width / 2 + (i % 10) * 8;
            int y = -9 - (i / 10) * 10;
            int low = i * 2;
            graphics.blitSprite(CONTAINER, x, y, 9, 9);
            if (before > low + 1) {
                graphics.blitSprite(FULL_LOST, x, y, 9, 9);
            } else if (before == low + 1) {
                graphics.blitSprite(HALF_LOST, x, y, 9, 9);
            }
            if (health > low + 1) {
                graphics.blitSprite(FULL, x, y, 9, 9);
            } else if (health == low + 1) {
                graphics.blitSprite(HALF, x, y, 9, 9);
            }
        }
    }

    /** Health in half hearts, as {@link #hearts} draws it. */
    private static int shown(float health) {
        return health <= 0.0F ? 0 : Math.max(1, Math.round(health));
    }

    /** Too many hearts for rows: a bar, with the health written over it. */
    private static void bar(GuiGraphics graphics, Font font, LivingEntity living, Track track) {
        float max = living.getMaxHealth();
        float health = Math.max(0.0F, living.getHealth());
        float before = track.flash > 0 ? Math.max(track.before, health) : health;
        int width = 81;
        int left = -width / 2;
        graphics.fill(left - 1, -7, left + width + 1, 0, 0xC0000000);
        graphics.fill(left, -6, left + Math.round(width * before / max), -1, 0xFFFFFFFF);
        graphics.fill(left, -6, left + Math.round(width * health / max), -1, 0xFFD3201C);
        String text = amount(health / 2.0F) + " / " + amount(max / 2.0F);
        int textWidth = font.width(text) + 1 + 9;
        outlined(graphics, font, text, -textWidth / 2, -18, 0xFFFFFFFF);
        graphics.blitSprite(FULL, -textWidth / 2 + font.width(text) + 1, -19, 9, 9);
    }

    /** A hit's damage in hearts ("-2" and a heart), rising from above the hearts and fading at the end. */
    private static void number(GuiGraphics graphics, Font font, Pop pop, float[] at, float age) {
        float left = POP_TICKS - age;
        int alpha = left < POP_FADE ? Math.round(255 * Mth.clamp(left / POP_FADE, 0.0F, 1.0F)) : 255;
        if (alpha < 8) return;
        String text = (pop.hearts < 0.0F ? "-" : "+") + amount(Math.abs(pop.hearts));
        int colour = (alpha << 24) | (pop.hearts < 0.0F ? 0xFF4A3D : 0x6BE36B);
        float eased = 1.0F - (1.0F - Math.min(age / POP_TICKS, 1.0F)) * (1.0F - Math.min(age / POP_TICKS, 1.0F));
        int width = font.width(text) + 1 + 9;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(at[0] + pop.side * width * 0.6F * POP_SIZE * scale,
                at[1] - (HEART_LIFT + pop.rows * 10 + 4 + eased * POP_RISE) * scale, 0.0F);
        pose.scale(POP_SIZE * scale, POP_SIZE * scale, 1.0F);
        outlined(graphics, font, text, -width / 2, -8, colour);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha / 255.0F);
        graphics.blitSprite(FULL, -width / 2 + font.width(text) + 1, -9, 9, 9);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    /** Text with a dark edge all round, so it reads over sky and forest alike. */
    private static void outlined(GuiGraphics graphics, Font font, String text, int x, int y, int colour) {
        int edge = (colour & 0xFF000000) | 0x1A0A08;
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, 1}, {-1, 1}, {1, -1}}) {
            graphics.drawString(font, text, x + d[0], y + d[1], edge, false);
        }
        graphics.drawString(font, text, x, y, colour, false);
    }

    /** Hearts as people count them: whole, or with one decimal ("2", "1.5", "0.3"). */
    private static String amount(float hearts) {
        float tenths = Math.round(hearts * 10.0F) / 10.0F;
        return tenths == Math.round(tenths)
                ? Integer.toString(Math.round(tenths))
                : String.format(Locale.ROOT, "%.1f", tenths);
    }
}
