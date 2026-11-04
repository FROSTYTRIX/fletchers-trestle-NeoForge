package net.frostytrix.fletcherstrestle.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The mod's key bindings. Each loader registers {@link #all()}; {@link ModClient#clientTick} reads them. */
public final class ClientKeybinds {
    private ClientKeybinds() {
    }

    public static final KeyMapping CYCLE_LEFT = new KeyMapping("key.fletcherstrestle.quiver_left", GLFW.GLFW_KEY_LEFT, "key.categories.fletcherstrestle");
    public static final KeyMapping CYCLE_RIGHT = new KeyMapping("key.fletcherstrestle.quiver_right", GLFW.GLFW_KEY_RIGHT, "key.categories.fletcherstrestle");
    public static final KeyMapping QUIVER_MODIFIER = ClientPlatform.INSTANCE.inGameKey("key.fletcherstrestle.quiver_modifier", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.fletcherstrestle");
    public static final KeyMapping FREE_LOOK_KEY = ClientPlatform.INSTANCE.inGameKey("key.fletcherstrestle.free_look", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.fletcherstrestle");
    public static final KeyMapping GALLOP_LOCK_KEY = ClientPlatform.INSTANCE.inGameKey("key.fletcherstrestle.gallop_lock_key", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.fletcherstrestle");
    public static final KeyMapping SCOPE_TOGGLE = ClientPlatform.INSTANCE.inGameKey("key.fletcherstrestle.scope_toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.fletcherstrestle");
    public static final KeyMapping OPEN_SKILLS = ClientPlatform.INSTANCE.inGameKey("key.fletcherstrestle.open_skills", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.fletcherstrestle");

    /**
     * The bindings shown in the controls screen. The quiver modifier isn't among them: it works
     * on its default key but can't be rebound.
     */
    public static List<KeyMapping> all() {
        return List.of(CYCLE_LEFT, CYCLE_RIGHT, FREE_LOOK_KEY, GALLOP_LOCK_KEY, SCOPE_TOGGLE, OPEN_SKILLS);
    }
}
