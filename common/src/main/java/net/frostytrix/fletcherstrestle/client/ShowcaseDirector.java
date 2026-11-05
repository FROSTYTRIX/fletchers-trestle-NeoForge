package net.frostytrix.fletcherstrestle.client;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Takes the mod page's screenshots by itself. Development only: it does
 * nothing in a released jar, nor in a dev run unless the system property
 * {@code fletcherstrestle.showcase} names a shot list (the {@code showcase} run
 * in build.gradle sets it from {@code -Pshots}).
 *
 * <p>Once the player is in a world it works down the list, one instruction a
 * line: {@code cmd <command>} runs a command, {@code wait <ticks>} waits,
 * {@code hud on|off} shows or hides the HUD, {@code camera first|back|front}
 * picks the view, {@code slot <0-8>} picks the held hotbar slot, {@code use} right-clicks once,
 * {@code hold <ticks>} holds right-click down that long (to draw a bow),
 * {@code screens keep|close} leaves open screens up (they're closed by default),
 * {@code click <dx> <dy>} clicks the open screen that many GUI pixels from its middle,
 * {@code config} opens the mod's config screen, {@code jei <category>} opens JEI on one of the mod's categories,
 * {@code shot <name>} saves the screen to {@code screenshots/<name>.png}, and
 * {@code quit} closes the game. Lines starting with {@code #} are skipped.</p>
 */
public final class ShowcaseDirector {

    private static final String PROPERTY = "fletcherstrestle.showcase";
    /** Ticks to let the world settle after joining before the first instruction. */
    private static final int SETTLE_TICKS = 100;

    private static Deque<String> script;
    private static int waiting = SETTLE_TICKS;
    private static boolean finished;
    private static boolean keepScreens;
    private static int holding;

    private ShowcaseDirector() {
    }

    private static int idle;

    public static void onClientTick() {
        if (finished || !Services.PLATFORM.isDevelopment()) return;
        String path = System.getProperty(PROPERTY);
        Minecraft minecraft = Minecraft.getInstance();
        if (path == null) return;
        if (minecraft.player == null || minecraft.level == null) {
            // Waiting for the world: say what's in the way, in case a prompt is holding it up.
            if (++idle % 200 == 0) {
                FletcherTrestle.LOGGER.info("[showcase] waiting for the world, on screen: {}",
                        minecraft.screen == null ? "none" : minecraft.screen.getClass().getName() + " " + minecraft.screen.getTitle().getString());
            }
            return;
        }
        if (script == null) {
            script = load(Path.of(path));
            if (script == null) {
                finished = true;
                return;
            }
            // Unattended: the window won't have focus, and the pause menu must stay out of the shots.
            minecraft.options.pauseOnLostFocus = false;
        }
        if (minecraft.screen != null && !keepScreens) {
            minecraft.setScreen(null);
        }
        if (holding > 0 && --holding == 0) {
            minecraft.options.keyUse.setDown(false);
        }
        if (waiting > 0) {
            waiting--;
            return;
        }
        while (!script.isEmpty()) {
            String line = script.poll().strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int space = line.indexOf(' ');
            String verb = space < 0 ? line : line.substring(0, space);
            String rest = space < 0 ? "" : line.substring(space + 1).strip();
            switch (verb) {
                case "cmd" -> minecraft.player.connection.sendCommand(rest.startsWith("/") ? rest.substring(1) : rest);
                case "wait" -> {
                    waiting = Integer.parseInt(rest);
                    return;
                }
                case "hud" -> minecraft.options.hideGui = rest.equals("off");
                case "camera" -> minecraft.options.setCameraType(switch (rest) {
                    case "back" -> net.minecraft.client.CameraType.THIRD_PERSON_BACK;
                    case "front" -> net.minecraft.client.CameraType.THIRD_PERSON_FRONT;
                    default -> net.minecraft.client.CameraType.FIRST_PERSON;
                });
                case "slot" -> minecraft.player.getInventory().selected = Integer.parseInt(rest);
                // One right-click with whatever is held, on whatever the crosshair is on.
                case "use" -> net.minecraft.client.KeyMapping.click(
                        com.mojang.blaze3d.platform.InputConstants.getKey(minecraft.options.keyUse.saveString()));
                case "screens" -> keepScreens = rest.equals("keep");
                case "config" -> minecraft.setScreen(ClientPlatform.INSTANCE.configScreen(minecraft.screen));
                case "jei" -> {
                    if (Services.PLATFORM.isModLoaded("jei")) {
                        net.frostytrix.fletcherstrestle.compat.jei.FletchersTrestleJeiPlugin.showCategory(rest);
                    }
                }
                case "hold" -> {
                    holding = Integer.parseInt(rest);
                    minecraft.options.keyUse.setDown(true);
                }
                case "click" -> {
                    if (minecraft.screen != null) {
                        String[] offset = rest.split(" ");
                        double x = minecraft.getWindow().getGuiScaledWidth() / 2.0 + Double.parseDouble(offset[0]);
                        double y = minecraft.getWindow().getGuiScaledHeight() / 2.0 + Double.parseDouble(offset[1]);
                        minecraft.screen.mouseClicked(x, y, 0);
                        minecraft.screen.mouseReleased(x, y, 0);
                    }
                }
                case "shot" -> {
                    Screenshot.grab(minecraft.gameDirectory, rest + ".png", minecraft.getMainRenderTarget(),
                            message -> FletcherTrestle.LOGGER.info("[showcase] {}", message.getString()));
                    // A frame for the next view to replace this one before anything else happens.
                    waiting = 2;
                    return;
                }
                case "quit" -> {
                    finished = true;
                    minecraft.stop();
                    return;
                }
                default -> FletcherTrestle.LOGGER.warn("[showcase] unknown instruction: {}", line);
            }
        }
        finished = true;
        FletcherTrestle.LOGGER.info("[showcase] shot list done");
    }

    private static Deque<String> load(Path path) {
        try {
            List<String> lines = Files.readAllLines(path);
            FletcherTrestle.LOGGER.info("[showcase] running {} ({} lines)", path, lines.size());
            return new ArrayDeque<>(lines);
        } catch (IOException e) {
            FletcherTrestle.LOGGER.error("[showcase] can't read shot list {}", path, e);
            return null;
        }
    }
}
