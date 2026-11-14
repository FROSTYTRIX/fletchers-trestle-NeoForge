package net.frostytrix.fletcherstrestle.client;

import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.garrison.WardenWinding;
import net.frostytrix.fletcherstrestle.network.WindingPacket;
import net.frostytrix.fletcherstrestle.network.WindingScreenPayload;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.lwjgl.glfw.GLFW;

/**
 * Winding a Bolt Warden: hold the use key to wind its spring. With skill checks
 * on, now and then a needle sweeps round the dial: press jump (or attack) as it
 * crosses the marked arc. Hitting the bright leading end of the arc overwinds the
 * spring a little past full; missing it, or not pressing, lets the ratchet slip
 * back and jams it for a moment. The checks come faster and the arc narrows as
 * the spring tightens.
 *
 * <p>The world stays visible behind it and nothing pauses: the server times the
 * winding, and only believes as much as that time allows ({@link WardenWinding}).
 * Closing the screen, or the server closing it, sends where the winding got to.</p>
 */
public class WindingScreen extends Screen {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "textures/gui/winding.png");

    // Where things are in the texture.
    private static final int DIAL = 112;
    private static final int NEEDLE_U = 112, NEEDLE_W = 7, NEEDLE_H = 52, NEEDLE_PIVOT = 46;
    private static final int KEY_U = 120, KEY_V = 48, KEY_SIZE = 32;
    private static final int GAUGE_V = 112, GAUGE_W = 166, GAUGE_H = 12;
    private static final int FILL_V = 124, OVERWIND_V = 132, FILL_H = 8;
    private static final int FULL_W = 128, OVER_W = 32;
    /** The track the arcs are drawn on, as radii from the dial's centre. */
    private static final int TRACK_IN = 37, TRACK_OUT = 46;

    private static final int GOOD = 0xFFB4783C;
    private static final int GREAT = 0xFFFFD84A;
    private static final int MISSED = 0xFFC0392B;

    /** Winding ticks between checks, at least the server's minimum. */
    private static final int CHECK_GAP_MIN = WardenWinding.MIN_CHECK_GAP;
    private static final int CHECK_GAP_SPREAD = 30;
    private static final float MISS_SLIP = 0.10f;
    private static final int JAM_TICKS = 15;
    private static final int DONE_TICKS = 12;

    private final RandomSource random = RandomSource.create();
    private final boolean minigame;
    private final float startSpring;
    private float progress;
    private float overwind;
    private int greats;

    private boolean holding;
    private boolean useKeyDown;
    private int windTicks;
    private int untilCheck;
    private int jam;
    private int done;
    private boolean sent;

    // The skill check in play, if any.
    private boolean checking;
    private int checkTicks;
    private float sweepSpeed;
    private float zoneStart;
    private float zoneEnd;
    private float greatEnd;
    /** Ticks left of the flash after a check: gold for great, bronze for good, red for a miss. */
    private int flash;
    private int flashColor;

    private WindingScreen(WindingScreenPayload payload) {
        super(payload.name());
        this.minigame = payload.minigame();
        this.startSpring = Math.min(1.0f, payload.spring());
        this.progress = startSpring;
        this.untilCheck = CHECK_GAP_MIN + random.nextInt(CHECK_GAP_SPREAD + 1);
    }

    public static void receive(WindingScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!payload.open()) {
            if (minecraft.screen instanceof WindingScreen) {
                minecraft.setScreen(null);
            }
            return;
        }
        minecraft.setScreen(new WindingScreen(payload));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------- input ----------------

    /**
     * Whether the use key is held: polled when it's a mouse button, as the click
     * that opened this may still be down. The key mapping itself counts too: the
     * game lets go of every key when a screen opens, so only something holding it
     * on purpose (the showcase director) has it down.
     */
    private boolean useHeld() {
        if (minecraft == null) return false;
        if (useKeyDown || minecraft.options.keyUse.isDown()) return true;
        long window = minecraft.getWindow().getWindow();
        for (int button = GLFW.GLFW_MOUSE_BUTTON_1; button <= GLFW.GLFW_MOUSE_BUTTON_LAST; button++) {
            if (minecraft.options.keyUse.matchesMouse(button)) {
                return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (minecraft != null) {
            if (minecraft.options.keyUse.matches(keyCode, scanCode)) {
                useKeyDown = true;
                return true;
            }
            if (minecraft.options.keyJump.matches(keyCode, scanCode) || minecraft.options.keyAttack.matches(keyCode, scanCode)) {
                press();
                return true;
            }
            if (minecraft.options.keyInventory.matches(keyCode, scanCode)) {
                onClose();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (minecraft != null && minecraft.options.keyUse.matches(keyCode, scanCode)) {
            useKeyDown = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft != null && (minecraft.options.keyAttack.matchesMouse(button) || minecraft.options.keyJump.matchesMouse(button))) {
            press();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** The check key: judged where the needle is this frame. */
    private void press() {
        if (!checking || minecraft == null) return;
        float angle = needle(minecraft.getTimer().getGameTimeDeltaPartialTick(false));
        if (angle >= zoneStart && angle <= greatEnd) {
            greats++;
            overwind = Math.min(WardenWinding.MAX_OVERWIND, overwind + WardenWinding.GREAT_BONUS);
            endCheck(GREAT);
            play(ModSounds.GARRISON_CHECK_GREAT.get(), 1.5f);
        } else if (angle >= zoneStart && angle <= zoneEnd) {
            endCheck(GOOD);
            play(ModSounds.GARRISON_CHECK.get(), 1.3f);
        } else {
            miss();
        }
    }

    // ---------------- winding ----------------

    @Override
    public void tick() {
        if (done > 0) {
            if (--done == 0) onClose();
            return;
        }
        if (minecraft != null && (minecraft.options.keyJump.consumeClick() | minecraft.options.keyAttack.consumeClick())) {
            // Clicks queued on the key mappings: the showcase director's taps.
            press();
        }
        boolean held = useHeld();
        if (held != holding) {
            holding = held;
            Services.NETWORK.sendToServer(WindingPacket.input(holding));
        }
        if (flash > 0) flash--;
        if (jam > 0) {
            jam--;
        } else if (holding && progress < 1.0f) {
            progress = Math.min(1.0f, progress + WardenWinding.WIND_RATE);
            if (windTicks++ % 4 == 0) {
                play(ModSounds.GARRISON_WIND.get(), 0.8f + 0.5f * progress);
            }
            if (minigame && !checking && --untilCheck <= 0) {
                startCheck();
            }
        }
        if (checking) {
            checkTicks++;
            // Past the arc without a press is a miss too.
            if (needle(0.0f) > zoneEnd + 6.0f) {
                miss();
            }
        }
        if (progress >= 1.0f) {
            checking = false;
            done = DONE_TICKS;
        }
    }

    private void startCheck() {
        float tight = progress;
        checking = true;
        checkTicks = 0;
        sweepSpeed = 360.0f / Mth.lerp(tight, 28.0f, 18.0f);
        float width = Mth.lerp(tight, 60.0f, 44.0f);
        zoneStart = 100.0f + random.nextFloat() * (280.0f - width - 100.0f);
        zoneEnd = zoneStart + width;
        greatEnd = zoneStart + Mth.lerp(tight, 18.0f, 14.0f);
        untilCheck = CHECK_GAP_MIN + random.nextInt(CHECK_GAP_SPREAD + 1);
        play(ModSounds.GARRISON_CHECK.get(), 0.9f);
    }

    private void miss() {
        progress = Math.max(startSpring, progress - MISS_SLIP);
        jam = JAM_TICKS;
        endCheck(MISSED);
        play(ModSounds.GARRISON_SLIP.get(), 1.0f);
    }

    private void endCheck(int color) {
        checking = false;
        flash = 8;
        flashColor = color;
    }

    /** The needle's angle, clockwise from twelve. */
    private float needle(float partial) {
        return (checkTicks + partial) * sweepSpeed;
    }

    private void play(SoundEvent sound, float pitch) {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.6f));
        }
    }

    @Override
    public void removed() {
        if (!sent) {
            sent = true;
            Services.NETWORK.sendToServer(new WindingPacket(WindingPacket.FINISH, progress, overwind, greats));
        }
        super.removed();
    }

    // ---------------- drawing ----------------

    /** No blur and no darkening: the warden stays in view. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int cy = height / 2 - 6;
        if (jam > 0) {
            // The ratchet slipping shakes the dial.
            cx += Math.round(Mth.sin((jam + partialTick) * 2.6f) * 2.0f * jam / JAM_TICKS);
        }
        int left = cx - DIAL / 2;
        int top = cy - DIAL / 2;

        graphics.drawCenteredString(font, title, cx, top - 14, 0xFFFFFF);
        graphics.blit(TEXTURE, left, top, 0, 0, DIAL, DIAL);

        if (checking) {
            arc(graphics, cx, cy, zoneStart, zoneEnd, GOOD);
            arc(graphics, cx, cy, zoneStart, greatEnd, GREAT);
        } else if (flash > 0) {
            arc(graphics, cx, cy, 0.0f, 360.0f, (flashColor & 0x00FFFFFF) | ((flash * 16) << 24));
        }

        // The key in the middle turns as the spring is wound: four turns from slack to full.
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0.0f);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(progress * 4.0f * 360.0f));
        graphics.blit(TEXTURE, -KEY_SIZE / 2, -KEY_SIZE / 2, KEY_U, KEY_V, KEY_SIZE, KEY_SIZE);
        graphics.pose().popPose();

        if (checking) {
            graphics.pose().pushPose();
            graphics.pose().translate(cx, cy, 0.0f);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(needle(partialTick)));
            // Half a pixel back, so it turns about the middle of its pivot pixel.
            graphics.pose().translate(-0.5f, -0.5f, 0.0f);
            graphics.blit(TEXTURE, -NEEDLE_W / 2, -NEEDLE_PIVOT, NEEDLE_U, 0, NEEDLE_W, NEEDLE_H);
            graphics.pose().popPose();
        }

        // The spring: wound up to full, then, past the brass post, the overwind in gold.
        int gx = cx - GAUGE_W / 2;
        int gy = top + DIAL + 6;
        graphics.blit(TEXTURE, gx, gy, 0, GAUGE_V, GAUGE_W, GAUGE_H);
        int full = Math.round(Mth.clamp(progress, 0.0f, 1.0f) * FULL_W);
        int over = Math.round(overwind / WardenWinding.MAX_OVERWIND * OVER_W);
        graphics.blit(TEXTURE, gx + 2, gy + 2, 0, FILL_V, full, FILL_H);
        graphics.blit(TEXTURE, gx + 4 + FULL_W, gy + 2, 0, OVERWIND_V, over, FILL_H);

        int hy = gy + GAUGE_H + 6;
        if (done > 0) {
            graphics.drawCenteredString(font, Component.translatable("screen.fletcherstrestle.winding.wound"), cx, hy, 0xFFD84A);
        } else {
            graphics.drawCenteredString(font, Component.translatable("screen.fletcherstrestle.winding.hold",
                    minecraft.options.keyUse.getTranslatedKeyMessage()), cx, hy, 0xFFFFFF);
            if (minigame) {
                graphics.drawCenteredString(font, Component.translatable("screen.fletcherstrestle.winding.check",
                        minecraft.options.keyJump.getTranslatedKeyMessage()), cx, hy + 11, 0xC8C8C8);
            }
        }
    }

    /** An arc on the dial's track, clockwise from {@code from} to {@code to} degrees. */
    private static void arc(GuiGraphics graphics, int cx, int cy, float from, float to, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(cx, cy, 0.0f);
        for (float a = from; a < to; a += 1.5f) {
            graphics.pose().pushPose();
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(a));
            graphics.fill(-1, -TRACK_OUT, 1, -TRACK_IN, color);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }
}
