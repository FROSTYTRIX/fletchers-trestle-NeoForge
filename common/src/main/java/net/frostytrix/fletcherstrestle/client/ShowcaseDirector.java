package net.frostytrix.fletcherstrestle.client;

import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Takes the mod page's screenshots and records its videos by itself.
 * Development only: it does nothing in a released jar, nor in a dev run unless
 * the system property {@code fletcherstrestle.showcase} names a shot list (the
 * {@code showcase} run in build.gradle sets it from {@code -Pshots}).
 *
 * <p>Once the player is in a world it works down the list, one instruction a
 * line: {@code cmd <command>} runs a command, {@code wait <ticks>} waits,
 * {@code hud on|off|clean|only <layers>} shows or hides the HUD ({@code clean}
 * keeps the hand and the toasts but no HUD), {@code camera first|back|front}
 * picks the view, {@code slot <0-8>} picks the held hotbar slot, {@code use} right-clicks once,
 * {@code hold <ticks>} holds right-click down that long (to draw a bow),
 * {@code press <key> <ticks>} holds forward, back, left, right, jump, sneak, sprint, use or attack,
 * {@code tap <key>} presses it once, {@code curios} opens the Curios screen (its key needs the window focused),
 * {@code screens keep|close} leaves open screens up (they're closed by default),
 * {@code click <dx> <dy>} clicks the open screen that many GUI pixels from its middle,
 * {@code type <text>} types into it and {@code key tab|enter|escape} presses that key on it,
 * {@code mouse <dx> <dy>} puts the pointer there (what it hovers lights up and shows its tooltip),
 * {@code quickmove <slot>} shift-clicks that slot of the open container screen,
 * {@code respawn} brings a dead player back (a world saved with its player dead opens on the death screen),
 * {@code shift on|off} holds Shift down (detailed tooltips; a click is then a shift-click),
 * {@code config} opens the mod's config screen, {@code jei <category>} opens JEI on one of the mod's categories
 * ({@code jei list off} hides its ingredient list beside inventories, {@code jei recipe <item>} shows what makes that item and {@code jei uses <item>} what it goes into,
 * the item written as /give takes it),
 * {@code shaders on|off} switches Iris's shader pack (when Iris is installed),
 * {@code shot <name>} saves the screen to {@code screenshots/<name>.png}, and
 * {@code quit} closes the game. Lines starting with {@code #} are skipped.</p>
 *
 * <p>With the system property {@code fletcherstrestle.world} it opens that world
 * from the title screen, creating it first if it doesn't exist (a normal world,
 * from the seed in {@code fletcherstrestle.seed}). {@code scout <biome>} takes
 * the player to the nearest place of that biome, to look for a place to film.
 * Coordinates may be written {@code ~} or {@code ~<offset>}: from the player's feet.</p>
 *
 * <p>For videos: {@code window [<w> <h>]} sizes the window in pixels (with no
 * size, the one for the {@code fletcherstrestle.format} property: vertical,
 * wide or 4k), {@code fov <wide> [<vertical>]} and {@code option <name> <value>}
 * set video options, {@code record <name>} and {@code record stop} record a clip
 * (see {@link ShowcaseRecorder}) and {@code mark <label>} notes a moment of it for the edit, {@code trace on|off} where the camera and
 * every arrow were each frame (so the edit can draw the arrows' paths). The free camera ({@code freecam on|off|player on|off})
 * films from anywhere while the player acts: {@code cam <x y z> <yaw pitch | at x y z>}
 * puts it somewhere, {@code glide <ticks> <x y z> [<yaw pitch | at x y z>] [ease]}
 * moves it, {@code orbit <ticks> <x y z> <radius> <height> <from yaw> <to yaw> [ease]}
 * circles a point, {@code track <entity type> [height] [lag]} or
 * {@code track point <x y z> [lag]} keeps it pointed at something, and
 * {@code follow <entity type|player> <dx dy dz>} rides along. {@code turn <ticks> <yaw> <pitch> [ease]}
 * and {@code face <ticks> <x y z> [ease]} turn the player's head smoothly;
 * {@code face track <entity type> [height] [lag]} keeps it on the nearest one of that type
 * (walking with the forward key then walks towards it) until {@code face off}.
 * Eases are linear, smooth (the default), in and out. {@code hand <in> <up> <back>}
 * moves the first-person hand (in blocks, towards the middle of the screen, up and
 * away), which a vertical frame would otherwise cut off; {@code hand off} puts it back.
 * {@code hand draw <in> <up> <back>} is where it goes while a bow or crossbow is drawn
 * ({@code hand draw off}: same as ever).
 * While the HUD is trimmed ({@code hud clean|only}), Jade's tooltip is hidden too.
 * {@code toasts off} keeps advancement and recipe toasts away ({@code toasts on} lets them back).
 * {@code health on [<scale>] [<entity type>...]} draws hearts over the mobs and each hit's damage
 * (see {@link ShowcaseHealth}); {@code health off} stops.
 * {@code slowmo <factor>} films in slow motion when the game can't draw 60 frames a
 * second: the tick rate drops by that factor and {@link ShowcaseRecorder} follows game
 * time ({@code slowmo off} goes back to real time). {@code pause on|off} stops the game on the frame it's on, the
 * player too (which {@code /tick freeze} leaves moving), while the camera moves and shots are taken: stills of a moment.</p>
 */
public final class ShowcaseDirector {

    private static final String PROPERTY = "fletcherstrestle.showcase";
    private static final String WORLD = "fletcherstrestle.world";
    private static final String SEED = "fletcherstrestle.seed";
    /** Ticks to let the world settle after joining before the first instruction. */
    private static final int SETTLE_TICKS = 100;

    private static Deque<String> script;
    private static int waiting = SETTLE_TICKS;
    /** What an {@code until} instruction waits for, and how many more ticks it waits at most. */
    @Nullable
    private static BooleanSupplier until;
    private static int untilTimeout;
    private static boolean finished;
    private static boolean keepScreens;
    /** Shift held down by the script (see {@code ScreenShiftMixin}). */
    private static boolean shift;
    private static boolean worldRequested;
    private static long ticks;
    private static final Map<String, Integer> pressed = new HashMap<>();
    /** The HUD layers left showing, or null for all of them. */
    @Nullable
    private static Set<String> hudLayers;
    @Nullable
    private static CameraType cameraBeforeFreecam;
    private static boolean toastsOff;
    /** The shader pack's settings file and what was in it before the director changed it (null: there was none). */
    @Nullable
    private static Path shaderOptionsBackup;
    @Nullable
    private static String shaderOptionsBefore;
    private static float handIn;
    private static float handUp;
    private static float handBack;
    @Nullable
    private static float[] handDraw;

    private ShowcaseDirector() {
    }

    private static int idle;

    /** Client ticks since the director started, plus the frame's partial tick: the camera moves' clock. */
    public static double time(float partialTick) {
        return ticks + partialTick;
    }

    /** Whether the director hides other mods' overlays, such as Jade's tooltip: only while it trims the HUD. */
    public static boolean hidesOverlays() {
        return hudLayers != null;
    }

    /** How far the first-person hand is moved: towards the middle of the screen, up, and away. Zero unless asked. */
    public static float handIn() {
        return handIn;
    }

    public static float handUp() {
        return handUp;
    }

    public static float handBack() {
        return handBack;
    }

    /** Ticks a drawn weapon takes to ease from the hand's offset to {@link #handDraw}'s. */
    public static final float HAND_DRAW_TICKS = 6.0F;

    /** The hand's offset (in, up, back) while it draws a bow or crossbow, or null to keep the usual one. */
    @Nullable
    public static float[] handDraw() {
        return handDraw;
    }

    /** Whether the director hides this HUD layer. */
    public static boolean hidesLayer(ResourceLocation layer) {
        Set<String> layers = hudLayers;
        return layers != null && !layer.equals(ShowcaseHealth.LAYER)
                && !layers.contains(layer.getPath()) && !layers.contains(layer.toString());
    }

    public static void onClientTick() {
        if (finished || !Services.PLATFORM.isDevelopment()) return;
        String path = System.getProperty(PROPERTY);
        Minecraft minecraft = Minecraft.getInstance();
        if (path == null) return;
        ticks++;
        if (minecraft.player == null || minecraft.level == null) {
            String world = System.getProperty(WORLD);
            if (world != null && !worldRequested && minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
                worldRequested = true;
                openWorld(minecraft, world);
            }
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
        if (minecraft.screen != null && !keepScreens && !(minecraft.screen instanceof Still)) {
            minecraft.setScreen(null);
        }
        if (toastsOff) {
            // Cleared every tick, before they've slid in: advancements and new recipes stay out of the shots.
            minecraft.getToasts().clear();
        }
        ShowcaseHealth.tick(minecraft);
        releaseKeys(minecraft);
        if (waiting > 0) {
            waiting--;
            return;
        }
        if (until != null) {
            if (!until.getAsBoolean() && --untilTimeout > 0) return;
            if (untilTimeout <= 0) FletcherTrestle.LOGGER.warn("[showcase] gave up waiting");
            until = null;
        }
        while (!script.isEmpty()) {
            String line = script.poll().strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int space = line.indexOf(' ');
            String verb = space < 0 ? line : line.substring(0, space);
            String rest = space < 0 ? "" : line.substring(space + 1).strip();
            try {
                if (!run(minecraft, verb, rest, line)) return;
            } catch (RuntimeException e) {
                FletcherTrestle.LOGGER.error("[showcase] can't run: {}", line, e);
            }
        }
        finished = true;
        ShowcaseRecorder.stop();
        FletcherTrestle.LOGGER.info("[showcase] shot list done");
    }

    /** Runs one instruction; false when the list should pause until a later tick. */
    private static boolean run(Minecraft minecraft, String verb, String rest, String line) {
        switch (verb) {
            case "cmd" -> minecraft.player.connection.sendCommand(rest.startsWith("/") ? rest.substring(1) : rest);
            // A command run straight on the integrated server as the player: no 256-character limit (a quiver
            // full of modular arrows doesn't fit in a chat command).
            case "run" -> {
                MinecraftServer server = minecraft.getSingleplayerServer();
                UUID uuid = minecraft.player.getUUID();
                if (server != null) {
                    server.execute(() -> {
                        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                        if (player != null) {
                            server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), rest);
                        }
                    });
                }
            }
            case "wait" -> {
                waiting = Integer.parseInt(rest);
                return false;
            }
            case "hud" -> hud(minecraft, rest);
            case "camera" -> minecraft.options.setCameraType(switch (rest) {
                case "back" -> CameraType.THIRD_PERSON_BACK;
                case "front" -> CameraType.THIRD_PERSON_FRONT;
                default -> CameraType.FIRST_PERSON;
            });
            case "slot" -> minecraft.player.getInventory().selected = Integer.parseInt(rest);
            // One right-click with whatever is held, on whatever the crosshair is on.
            case "use" -> KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(minecraft.options.keyUse.saveString()));
            case "tap" -> {
                KeyMapping key = key(minecraft, rest);
                KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(key.saveString()));
            }
            case "curios" -> openCurios(minecraft);
            case "press" -> {
                String[] words = words(rest);
                press(minecraft, words[0], Integer.parseInt(words[1]));
            }
            case "release" -> {
                key(minecraft, rest).setDown(false);
                pressed.remove(rest);
            }
            case "screens" -> keepScreens = rest.equals("keep");
            case "pause" -> {
                if (rest.equals("on")) {
                    minecraft.setScreen(new Still());
                } else if (minecraft.screen instanceof Still) {
                    minecraft.setScreen(null);
                }
            }
            case "icons" -> {
                // icons <cell px> <item> | <item> | ... : a sheet of item renders on a magenta key
                int space = rest.indexOf(' ');
                keepScreens = true;
                minecraft.setScreen(ShowcaseIcons.of(minecraft, rest.substring(space + 1), Integer.parseInt(rest.substring(0, space))));
            }
            case "shaders" -> shaders(minecraft, words(rest));
            case "slowmo" -> {
                double factor = rest.equals("off") ? 1.0 : Double.parseDouble(rest);
                ShowcaseRecorder.setSlowdown(factor);
                minecraft.player.connection.sendCommand(String.format(Locale.ROOT, "tick rate %.4f", 20.0 / Math.max(1.0, factor)));
                FletcherTrestle.LOGGER.info("[showcase] slow motion x{}", factor);
            }
            case "config" -> minecraft.setScreen(ClientPlatform.INSTANCE.configScreen(minecraft.screen));
            case "jei" -> {
                if (Services.PLATFORM.isModLoaded("jei")) {
                    if (rest.startsWith("list ")) {
                        net.frostytrix.fletcherstrestle.compat.jei.FletchersTrestleJeiPlugin.showIngredientList(rest.endsWith("on"));
                    } else if (rest.startsWith("recipe ") || rest.startsWith("uses ")) {
                        boolean uses = rest.startsWith("uses ");
                        net.minecraft.world.item.ItemStack stack = parseStack(minecraft, rest.substring(uses ? 5 : 7).trim());
                        if (stack != null) {
                            net.frostytrix.fletcherstrestle.compat.jei.FletchersTrestleJeiPlugin.showRecipesFor(stack, uses);
                        }
                    } else {
                        net.frostytrix.fletcherstrestle.compat.jei.FletchersTrestleJeiPlugin.showCategory(rest);
                    }
                }
            }
            case "hold" -> press(minecraft, "use", Integer.parseInt(rest));
            case "click" -> {
                if (minecraft.screen != null) {
                    String[] offset = words(rest);
                    double x = minecraft.getWindow().getGuiScaledWidth() / 2.0 + Double.parseDouble(offset[0]);
                    double y = minecraft.getWindow().getGuiScaledHeight() / 2.0 + Double.parseDouble(offset[1]);
                    minecraft.screen.mouseClicked(x, y, 0);
                    minecraft.screen.mouseReleased(x, y, 0);
                }
            }
            case "shift" -> shift = rest.equals("on");
            case "respawn" -> {
                if (minecraft.player != null && minecraft.player.isDeadOrDying()) minecraft.player.respawn();
            }
            case "mouse" -> {
                String[] offset = words(rest);
                var window = minecraft.getWindow();
                double x = window.getGuiScaledWidth() / 2.0 + Double.parseDouble(offset[0]);
                double y = window.getGuiScaledHeight() / 2.0 + Double.parseDouble(offset[1]);
                pointer(minecraft, x * window.getScreenWidth() / window.getGuiScaledWidth(),
                        y * window.getScreenHeight() / window.getGuiScaledHeight());
            }
            case "quickmove" -> {
                if (minecraft.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen
                        && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, Integer.parseInt(rest),
                            0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, minecraft.player);
                }
            }
            case "type" -> {
                if (minecraft.screen != null) {
                    rest.chars().forEach(c -> minecraft.screen.charTyped((char) c, 0));
                }
            }
            case "key" -> {
                if (minecraft.screen != null) {
                    minecraft.screen.keyPressed(switch (rest) {
                        case "tab" -> org.lwjgl.glfw.GLFW.GLFW_KEY_TAB;
                        case "enter" -> org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
                        default -> org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
                    }, 0, 0);
                }
            }
            case "shot" -> {
                Screenshot.grab(minecraft.gameDirectory, rest + ".png", minecraft.getMainRenderTarget(),
                        message -> FletcherTrestle.LOGGER.info("[showcase] {}", message.getString()));
                // A frame for the next view to replace this one before anything else happens.
                waiting = 2;
                return false;
            }
            case "window" -> {
                resize(minecraft, rest);
                // a few frames for the game (and a shader pack) to rebuild its buffers at the new size
                waiting = 10;
                return false;
            }
            case "fov" -> {
                String[] values = words(rest);
                String value = values.length > 1 && format().equals("vertical") ? values[1] : values[0];
                minecraft.options.fov().set(Integer.parseInt(value));
            }
            case "option" -> option(minecraft, words(rest));
            case "record" -> {
                if (rest.equals("stop")) {
                    ShowcaseRecorder.stop();
                } else {
                    ShowcaseRecorder.start(rest + "-" + format());
                }
            }
            case "mark" -> ShowcaseRecorder.mark(rest);
            case "trace" -> ShowcaseRecorder.setTracing(rest.trim().equals("on"));
            case "freecam" -> freecam(minecraft, rest);
            case "cam" -> ShowcaseCamera.jump(pose(words(rest), 0));
            case "glide" -> glide(words(rest));
            case "orbit" -> {
                String[] w = words(rest);
                ShowcaseCamera.orbit(ticks, Double.parseDouble(w[0]), vec(w, 1), Double.parseDouble(w[4]), Double.parseDouble(w[5]),
                        Double.parseDouble(w[6]), Double.parseDouble(w[7]), ease(w, 8));
            }
            case "track" -> track(minecraft, words(rest));
            case "follow" -> {
                String[] w = words(rest);
                if (w[0].equals("off")) {
                    ShowcaseCamera.jump(ShowcaseCamera.afterSetup(0.0f));
                } else {
                    Entity entity = w[0].equals("player") ? minecraft.player : nearest(minecraft, w[0]);
                    if (entity != null) ShowcaseCamera.follow(entity, vec(w, 1));
                }
            }
            case "turn" -> {
                String[] w = words(rest);
                ShowcaseCamera.turnActor(minecraft.player, ticks, Double.parseDouble(w[0]),
                        Float.parseFloat(w[1]), Float.parseFloat(w[2]), ease(w, 3));
            }
            case "face" -> {
                String[] t = words(rest);
                if (t[0].equals("off")) {
                    ShowcaseCamera.trackActor(null, 0.0, 0.0);
                    return true;
                }
                if (t[0].equals("track")) {
                    // a mob that just died stays in the world for its death animation: aim at the next one
                    Entity target = nearest(minecraft, t[1], true);
                    ShowcaseCamera.trackActor(target, t.length > 2 ? Double.parseDouble(t[2]) : 1.5, t.length > 3 ? Double.parseDouble(t[3]) : 0.0);
                    if (target == null) FletcherTrestle.LOGGER.warn("[showcase] nothing to face: no {} nearby", t[1]);
                    return true;
                }
                String[] w = words(rest);
                Vec3 eye = minecraft.player.getEyePosition();
                ShowcaseCamera.Pose look = new ShowcaseCamera.Pose(eye.x, eye.y, eye.z, 0, 0).facing(vec(w, 1));
                ShowcaseCamera.turnActor(minecraft.player, ticks, Double.parseDouble(w[0]), look.yaw(), look.pitch(), ease(w, 4));
            }
            case "scout" -> scout(minecraft, rest);
            case "until" -> {
                waitUntil(minecraft, words(rest));
                return false;
            }
            case "log" -> FletcherTrestle.LOGGER.info("[showcase] {}", rest);
            case "health" -> ShowcaseHealth.set(words(rest));
            case "toasts" -> toastsOff = rest.equals("off");
            case "hand" -> {
                String[] w = words(rest);
                if (w.length > 0 && w[0].equals("draw")) {
                    handDraw = w.length < 2 || w[1].equals("off") ? null : new float[]{Float.parseFloat(w[1]),
                            w.length > 2 ? Float.parseFloat(w[2]) : 0.0F, w.length > 3 ? Float.parseFloat(w[3]) : 0.0F};
                    return true;
                }
                boolean off = w.length == 0 || w[0].equals("off");
                handIn = off ? 0.0F : Float.parseFloat(w[0]);
                handUp = off || w.length < 2 ? 0.0F : Float.parseFloat(w[1]);
                handBack = off || w.length < 3 ? 0.0F : Float.parseFloat(w[2]);
            }
            case "quit" -> {
                finished = true;
                ShowcaseRecorder.stop();
                ShowcaseRecorder.awaitWriters();
                restoreShaderOptions(minecraft);
                minecraft.stop();
                return false;
            }
            default -> FletcherTrestle.LOGGER.warn("[showcase] unknown instruction: {}", line);
        }
        return true;
    }

    private static String format() {
        return System.getProperty("fletcherstrestle.format", "wide").toLowerCase(Locale.ROOT);
    }

    private static String[] words(String rest) {
        return rest.isEmpty() ? new String[0] : rest.split("\\s+");
    }

    /** Three coordinates from {@code at}; {@code ~} ones are from the player's feet. */
    private static Vec3 vec(String[] words, int at) {
        Vec3 feet = Minecraft.getInstance().player.position();
        return new Vec3(coordinate(words[at], feet.x), coordinate(words[at + 1], feet.y), coordinate(words[at + 2], feet.z));
    }

    private static double coordinate(String word, double from) {
        if (!word.startsWith("~")) return Double.parseDouble(word);
        return word.length() == 1 ? from : from + Double.parseDouble(word.substring(1));
    }

    private static ShowcaseCamera.Ease ease(String[] words, int at) {
        return words.length > at ? ShowcaseCamera.Ease.valueOf(words[at].toUpperCase(Locale.ROOT)) : ShowcaseCamera.Ease.SMOOTH;
    }

    /** {@code x y z yaw pitch} or {@code x y z at tx ty tz}, starting at {@code at}. */
    private static ShowcaseCamera.Pose pose(String[] words, int at) {
        Vec3 position = vec(words, at);
        ShowcaseCamera.Pose pose = new ShowcaseCamera.Pose(position.x, position.y, position.z, 0, 0);
        if (words[at + 3].equals("at")) return pose.facing(vec(words, at + 4));
        return new ShowcaseCamera.Pose(position.x, position.y, position.z, Float.parseFloat(words[at + 3]), Float.parseFloat(words[at + 4]));
    }

    /** {@code glide <ticks> <x y z> [<yaw pitch> | at <x y z>] [ease]} */
    private static void glide(String[] w) {
        double length = Double.parseDouble(w[0]);
        Vec3 to = vec(w, 1);
        Float yaw = null;
        Float pitch = null;
        int easeAt = 4;
        if (w.length > 4 && w[4].equals("at")) {
            ShowcaseCamera.Pose look = new ShowcaseCamera.Pose(to.x, to.y, to.z, 0, 0).facing(vec(w, 5));
            yaw = look.yaw();
            pitch = look.pitch();
            easeAt = 8;
        } else if (w.length > 5 && isNumber(w[4])) {
            yaw = Float.parseFloat(w[4]);
            pitch = Float.parseFloat(w[5]);
            easeAt = 6;
        }
        ShowcaseCamera.glide(ticks, length, to.x, to.y, to.z, yaw, pitch, ease(w, easeAt));
    }

    private static boolean isNumber(String word) {
        if (word.startsWith("~")) return true;
        try {
            Double.parseDouble(word);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * {@code until golem <idle|tinkering|alert|manning|reloading|running_down> [timeout]}: the nearest warden is in that state;
     * {@code until gone <entity type> [timeout]}: none of those are left alive;
     * {@code until near <entity type> <x y z> <radius> [timeout]}: one is that close to the point;
     * {@code until close <entity type> <radius> [timeout]}: the nearest one is that close to the player;
     * {@code until far <entity type> <radius> [timeout]}: every one is at least that far from the player;
     * {@code until moves [timeout]}: the player walks, turns, clicks or opens a screen.
     * The timeout is in ticks, 600 by default.
     */
    private static void waitUntil(Minecraft minecraft, String[] w) {
        int timeout = 600;
        switch (w[0]) {
            case "golem" -> {
                byte state = switch (w[1]) {
                    case "tinkering" -> GarrisonGolemEntity.TINKERING;
                    case "alert" -> GarrisonGolemEntity.ALERT;
                    case "manning" -> GarrisonGolemEntity.MANNING;
                    case "reloading" -> GarrisonGolemEntity.RELOADING;
                    case "running_down" -> GarrisonGolemEntity.RUNNING_DOWN;
                    default -> GarrisonGolemEntity.IDLE;
                };
                if (w.length > 2) timeout = Integer.parseInt(w[2]);
                until = () -> nearest(minecraft, "fletcherstrestle:garrison_golem") instanceof GarrisonGolemEntity golem
                        && golem.getGarrisonState() == state;
            }
            case "gone" -> {
                if (w.length > 2) timeout = Integer.parseInt(w[2]);
                String type = w[1];
                until = () -> {
                    Entity entity = nearest(minecraft, type);
                    return entity == null || !entity.isAlive();
                };
            }
            case "moves" -> {
                // the player walks, turns or clicks: hand-played shots start recording there
                if (w.length > 1) timeout = Integer.parseInt(w[1]);
                var player = minecraft.player;
                Vec3 at = player.position();
                float yaw = player.getYRot();
                float pitch = player.getXRot();
                until = () -> player.position().distanceToSqr(at) > 0.0025
                        || Math.abs(Mth.wrapDegrees(player.getYRot() - yaw)) > 1.5f
                        || Math.abs(player.getXRot() - pitch) > 1.5f
                        || minecraft.options.keyUse.isDown() || minecraft.options.keyAttack.isDown()
                        || minecraft.screen != null;
            }
            case "far" -> {
                // every one of that type is at least this far from the player (a herd that ran off)
                String type = w[1];
                double radius = Double.parseDouble(w[2]);
                if (w.length > 3) timeout = Integer.parseInt(w[3]);
                until = () -> {
                    Entity entity = nearest(minecraft, type);
                    return entity == null || entity.distanceTo(minecraft.player) >= radius;
                };
            }
            case "away" -> {
                // the player is at least this far from a point (swapped across a gap, up a rope)
                Vec3 point = vec(w, 1);
                double radius = Double.parseDouble(w[4]);
                if (w.length > 5) timeout = Integer.parseInt(w[5]);
                until = () -> minecraft.player.position().distanceTo(point) >= radius;
            }
            case "close" -> {
                // the nearest one of that type is within this distance of the player
                String type = w[1];
                double radius = Double.parseDouble(w[2]);
                if (w.length > 3) timeout = Integer.parseInt(w[3]);
                until = () -> {
                    Entity entity = nearest(minecraft, type);
                    return entity != null && entity.distanceTo(minecraft.player) <= radius;
                };
            }
            case "near" -> {
                Vec3 point = vec(w, 2);
                double radius = Double.parseDouble(w[5]);
                if (w.length > 6) timeout = Integer.parseInt(w[6]);
                String type = w[1];
                until = () -> {
                    Entity entity = nearest(minecraft, type);
                    return entity != null && entity.position().distanceTo(point) <= radius;
                };
            }
            default -> {
                FletcherTrestle.LOGGER.warn("[showcase] can't wait until {}", String.join(" ", w));
                return;
            }
        }
        untilTimeout = timeout;
    }

    /** {@code track <entity type> [height] [lag]}, {@code track point <x y z> [lag]} or {@code track off} */
    private static void track(Minecraft minecraft, String[] w) {
        if (w[0].equals("off")) {
            ShowcaseCamera.untrack();
        } else if (w[0].equals("point")) {
            ShowcaseCamera.track(vec(w, 1), w.length > 4 ? Double.parseDouble(w[4]) : 0.0);
        } else {
            Entity entity = nearest(minecraft, w[0]);
            if (entity == null) {
                FletcherTrestle.LOGGER.warn("[showcase] nothing to track: no {} nearby", w[0]);
                return;
            }
            ShowcaseCamera.track(entity, w.length > 1 ? Double.parseDouble(w[1]) : entity.getBbHeight() * 0.6,
                    w.length > 2 ? Double.parseDouble(w[2]) : 0.0);
        }
    }

    /** The entity of that type nearest the player, as the client sees it. */
    @Nullable
    private static Entity nearest(Minecraft minecraft, String type) {
        return nearest(minecraft, type, false);
    }

    private static Entity nearest(Minecraft minecraft, String type, boolean living) {
        EntityType<?> wanted = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type));
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity.getType() != wanted || entity == minecraft.player) continue;
            if (living && entity instanceof net.minecraft.world.entity.LivingEntity mob && mob.isDeadOrDying()) continue;
            double distance = entity.distanceToSqr(minecraft.player);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    /** Whether the script holds Shift down. */
    public static boolean shiftHeld() {
        return shift;
    }

    /**
     * Moves the pointer the game sees without touching the real one (a screen reads it each frame to know what is
     * hovered). The window has no focus while filming, so nothing else moves it.
     */
    /** An item as /give writes it, components and all; null (and a warning) if it doesn't parse. */
    private static net.minecraft.world.item.ItemStack parseStack(Minecraft minecraft, String text) {
        try {
            var result = new net.minecraft.commands.arguments.item.ItemParser(minecraft.level.registryAccess())
                    .parse(new com.mojang.brigadier.StringReader(text));
            return new net.minecraft.world.item.ItemStack(result.item(), 1, result.components());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            FletcherTrestle.LOGGER.warn("[showcase] can't read the item {}: {}", text, e.getMessage());
            return null;
        }
    }

    /** Asks the server for the Curios screen, as its key does: the key only works while the window has focus. */
    private static void openCurios(Minecraft minecraft) {
        try {
            Object payload = Class.forName("top.theillusivec4.curios.common.network.client.CPacketOpenCurios")
                    .getConstructor(net.minecraft.world.item.ItemStack.class).newInstance(net.minecraft.world.item.ItemStack.EMPTY);
            minecraft.getConnection().send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(
                    (net.minecraft.network.protocol.common.custom.CustomPacketPayload) payload));
        } catch (ReflectiveOperationException | ClassCastException e) {
            FletcherTrestle.LOGGER.warn("[showcase] can't open the Curios screen", e);
        }
    }

    private static void pointer(Minecraft minecraft, double x, double y) {
        try {
            var xpos = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
            var ypos = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
            xpos.setAccessible(true);
            ypos.setAccessible(true);
            xpos.setDouble(minecraft.mouseHandler, x);
            ypos.setDouble(minecraft.mouseHandler, y);
        } catch (ReflectiveOperationException e) {
            FletcherTrestle.LOGGER.warn("[showcase] can't move the pointer", e);
        }
    }

    private static void freecam(Minecraft minecraft, String rest) {
        switch (rest) {
            case "on" -> {
                if (!ShowcaseCamera.isOn()) cameraBeforeFreecam = minecraft.options.getCameraType();
                // A third-person view keeps the hand out of the shot and draws the player whole.
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // The view's bob and damage tilt would shake the free camera too.
                minecraft.options.bobView().set(false);
                minecraft.options.damageTiltStrength().set(0.0);
                ShowcaseCamera.start(minecraft);
            }
            case "off" -> {
                ShowcaseCamera.stop();
                if (cameraBeforeFreecam != null) minecraft.options.setCameraType(cameraBeforeFreecam);
                cameraBeforeFreecam = null;
            }
            case "player on" -> ShowcaseCamera.showPlayer(true);
            case "player off" -> ShowcaseCamera.showPlayer(false);
            default -> FletcherTrestle.LOGGER.warn("[showcase] freecam on, off, player on or player off, not {}", rest);
        }
    }

    private static void hud(Minecraft minecraft, String rest) {
        String[] w = words(rest);
        minecraft.options.hideGui = w.length > 0 && w[0].equals("off");
        if (w.length == 0 || w[0].equals("on") || w[0].equals("off")) {
            hudLayers = null;
        } else if (w[0].equals("clean")) {
            // the hand and toasts stay (they aren't HUD layers), and so do the spyglass and pumpkin overlays
            hudLayers = Set.of("camera_overlays");
        } else if (w[0].equals("only")) {
            hudLayers = new HashSet<>(Arrays.asList(w).subList(1, w.length));
        }
    }

    private static void press(Minecraft minecraft, String name, int length) {
        key(minecraft, name).setDown(true);
        pressed.put(name, length);
    }

    private static void releaseKeys(Minecraft minecraft) {
        var held = pressed.entrySet().iterator();
        while (held.hasNext()) {
            var entry = held.next();
            int left = entry.getValue() - 1;
            if (left <= 0) {
                key(minecraft, entry.getKey()).setDown(false);
                held.remove();
            } else {
                entry.setValue(left);
            }
        }
    }

    private static KeyMapping key(Minecraft minecraft, String name) {
        var options = minecraft.options;
        return switch (name) {
            case "forward" -> options.keyUp;
            case "back" -> options.keyDown;
            case "left" -> options.keyLeft;
            case "right" -> options.keyRight;
            case "jump" -> options.keyJump;
            case "sneak" -> options.keyShift;
            case "sprint" -> options.keySprint;
            case "use" -> options.keyUse;
            case "attack" -> options.keyAttack;
            case "inventory" -> options.keyInventory;
            case "scope" -> ClientKeybinds.SCOPE_TOGGLE;
            case "skills" -> ClientKeybinds.OPEN_SKILLS;
            case "quiver" -> ClientKeybinds.QUIVER_MODIFIER;
            case "quiver_left" -> ClientKeybinds.CYCLE_LEFT;
            case "quiver_right" -> ClientKeybinds.CYCLE_RIGHT;
            case "free_look" -> ClientKeybinds.FREE_LOOK_KEY;
            case "gallop" -> ClientKeybinds.GALLOP_LOCK_KEY;
            // any other binding by its name, another mod's too (key.curios.open.desc)
            default -> Arrays.stream(options.keyMappings).filter(k -> k.getName().equals(name)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("no key called " + name));
        };
    }

    /** Sizes the window so the game draws {@code w} x {@code h} pixels (a Retina screen draws two per point). */
    private static void resize(Minecraft minecraft, String rest) {
        String[] w = words(rest);
        int width;
        int height;
        if (w.length >= 2) {
            width = Integer.parseInt(w[0]);
            height = Integer.parseInt(w[1]);
        } else {
            switch (format()) {
                case "vertical" -> {
                    width = 1080;
                    height = 1920;
                }
                case "4k" -> {
                    width = 3840;
                    height = 2160;
                }
                default -> {
                    width = 1920;
                    height = 1080;
                }
            }
        }
        long handle = minecraft.getWindow().getWindow();
        int[] windowWidth = new int[1];
        int[] windowHeight = new int[1];
        int[] pixelWidth = new int[1];
        int[] pixelHeight = new int[1];
        GLFW.glfwGetWindowSize(handle, windowWidth, windowHeight);
        GLFW.glfwGetFramebufferSize(handle, pixelWidth, pixelHeight);
        double scale = windowWidth[0] > 0 ? pixelWidth[0] / (double) windowWidth[0] : 1.0;
        // below the menu bar and the window's title bar
        GLFW.glfwSetWindowPos(handle, 0, 72);
        GLFW.glfwSetWindowSize(handle, (int) Math.round(width / scale), (int) Math.round(height / scale));
        FletcherTrestle.LOGGER.info("[showcase] window set to draw {}x{}", width, height);
    }

    private static void option(Minecraft minecraft, String[] w) {
        var options = minecraft.options;
        String value = w.length > 1 ? w[1] : "";
        boolean on = value.equals("on");
        switch (w[0]) {
            case "fps" -> {
                options.framerateLimit().set(Integer.parseInt(value));
                minecraft.getWindow().setFramerateLimit(Integer.parseInt(value));
            }
            case "vsync" -> {
                options.enableVsync().set(on);
                minecraft.getWindow().updateVsync(on);
            }
            case "bob" -> options.bobView().set(on);
            case "autojump" -> options.autoJump().set(on);
            case "fovfx" -> options.fovEffectScale().set(Double.parseDouble(value));
            case "render" -> options.renderDistance().set(Integer.parseInt(value));
            case "shadows" -> options.entityShadows().set(on);
            // F3+H: durability and ids in tooltips
            case "tooltips" -> options.advancedItemTooltips = on;
            case "volume" -> options.getSoundSourceOptionInstance(SoundSource.valueOf(value.toUpperCase(Locale.ROOT)))
                    .set(Double.parseDouble(w[2]));
            case "gui" -> {
                options.guiScale().set(Integer.parseInt(value));
                minecraft.resizeDisplay();
            }
            default -> FletcherTrestle.LOGGER.warn("[showcase] unknown option: {}", w[0]);
        }
    }

    /** Opens a world from the title screen, or creates it: a normal world with the default rules but no day cycle, weather or mob spawning. */
    private static void openWorld(Minecraft minecraft, String name) {
        if (minecraft.getLevelSource().levelExists(name)) {
            FletcherTrestle.LOGGER.info("[showcase] opening world {}", name);
            minecraft.createWorldOpenFlows().openWorld(name, () -> minecraft.setScreen(new TitleScreen()));
            return;
        }
        long seed = WorldOptions.parseSeed(System.getProperty(SEED, "")).orElse(WorldOptions.randomSeed());
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, rules,
                WorldDataConfiguration.DEFAULT);
        FletcherTrestle.LOGGER.info("[showcase] creating world {} from seed {}", name, seed);
        minecraft.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(seed, true, false),
                WorldPresets::createNormalWorldDimensions, minecraft.screen);
    }

    /** Takes the player to the nearest place of a biome, on the ground, and logs where it is. */
    private static void scout(Minecraft minecraft, String biome) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server == null) return;
        ResourceLocation id = ResourceLocation.parse(biome);
        UUID uuid = minecraft.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) return;
            var level = player.serverLevel();
            var found = level.findClosestBiome3d(holder -> holder.is(id), player.blockPosition(), 6400, 32, 64);
            if (found == null) {
                FletcherTrestle.LOGGER.warn("[showcase] no {} within 6400 blocks", biome);
                return;
            }
            BlockPos at = found.getFirst();
            // the heightmap of a chunk that isn't loaded reads as the bottom of the world
            level.getChunk(at.getX() >> 4, at.getZ() >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            player.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, player.getYRot(), player.getXRot());
            FletcherTrestle.LOGGER.info("[showcase] {} at {} {} {}", biome, at.getX(), y, at.getZ());
        });
    }

    /** Turns the shader pack on or off, when Iris is installed (a dev run with -Pwith=shaders). */
    /**
     * {@code shaders on|off [OPTION=value ...]}: the options are written to the shader pack's
     * settings file first (Iris reads it when it loads the pack), e.g. slower plant and water
     * animations to match slow motion. The file is put back as it was when the director quits.
     */
    private static void shaders(Minecraft minecraft, String[] w) {
        boolean on = w.length > 0 && w[0].equals("on");
        if (on && w.length > 1) {
            Path file = shaderOptionsFile(minecraft);
            if (file == null) {
                FletcherTrestle.LOGGER.warn("[showcase] no shader pack chosen in config/iris.properties: options ignored");
            } else {
                try {
                    if (shaderOptionsBackup == null) {
                        shaderOptionsBackup = file;
                        shaderOptionsBefore = Files.exists(file) ? Files.readString(file) : null;
                    }
                    java.util.Properties options = new java.util.Properties();
                    if (Files.exists(file)) {
                        try (var reader = Files.newBufferedReader(file)) {
                            options.load(reader);
                        }
                    }
                    for (int i = 1; i < w.length; i++) {
                        String[] pair = w[i].split("=", 2);
                        if (pair.length == 2) options.setProperty(pair[0], pair[1]);
                    }
                    try (var writer = Files.newBufferedWriter(file)) {
                        options.store(writer, null);
                    }
                } catch (IOException e) {
                    FletcherTrestle.LOGGER.warn("[showcase] can't write the shader options to {}", file, e);
                }
            }
        }
        setShaders(on);
    }

    @Nullable
    private static Path shaderOptionsFile(Minecraft minecraft) {
        Path config = minecraft.gameDirectory.toPath().resolve("config").resolve("iris.properties");
        try (var reader = Files.newBufferedReader(config)) {
            java.util.Properties iris = new java.util.Properties();
            iris.load(reader);
            String pack = iris.getProperty("shaderPack");
            return pack == null || pack.isBlank() ? null : minecraft.gameDirectory.toPath().resolve("shaderpacks").resolve(pack + ".txt");
        } catch (IOException e) {
            return null;
        }
    }

    private static void restoreShaderOptions(Minecraft minecraft) {
        if (shaderOptionsBackup == null) return;
        try {
            if (shaderOptionsBefore == null) {
                Files.deleteIfExists(shaderOptionsBackup);
            } else {
                Files.writeString(shaderOptionsBackup, shaderOptionsBefore);
            }
        } catch (IOException e) {
            FletcherTrestle.LOGGER.warn("[showcase] can't put back {}", shaderOptionsBackup, e);
        }
        shaderOptionsBackup = null;
    }

    private static void setShaders(boolean on) {
        if (net.frostytrix.fletcherstrestle.compat.iris.IrisCompat.setShadersEnabled(on)) {
            FletcherTrestle.LOGGER.info("[showcase] shaders {}", on ? "on" : "off");
        } else {
            FletcherTrestle.LOGGER.warn("[showcase] can't turn shaders {}: is Iris installed?", on ? "on" : "off");
        }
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

    /** Draws nothing and pauses the game like the pause menu: the integrated server and the player stop with it. */
    private static final class Still extends net.minecraft.client.gui.screens.Screen {
        Still() {
            super(net.minecraft.network.chat.Component.empty());
        }

        @Override
        public boolean isPauseScreen() {
            return true;
        }

        @Override
        public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        }

        @Override
        public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        }
    }
}
