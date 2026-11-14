package net.frostytrix.fletcherstrestle.compat.iris;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.Services;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * What the renderers need to know about Iris, read through its public API (same package on both loaders) by
 * reflection, so nothing here needs Iris to be installed. Without Iris every answer is "no".
 */
public final class IrisCompat {

    private static final MethodHandle SHADER_PACK_IN_USE;
    private static final MethodHandle SHADOW_PASS;
    private static final MethodHandle CONFIG;
    private static final MethodHandle SET_SHADERS;

    static {
        MethodHandle packInUse = null, shadowPass = null, config = null, setShaders = null;
        if (Services.PLATFORM.isModLoaded("iris")) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                packInUse = lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
                shadowPass = lookup.findVirtual(api, "isRenderingShadowPass", MethodType.methodType(boolean.class)).bindTo(instance);
                Class<?> configType = Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig");
                config = lookup.findVirtual(api, "getConfig", MethodType.methodType(configType)).bindTo(instance);
                setShaders = lookup.findVirtual(configType, "setShadersEnabledAndApply",
                        MethodType.methodType(void.class, boolean.class));
            } catch (ReflectiveOperationException | RuntimeException e) {
                FletcherTrestle.LOGGER.warn("Iris is installed but its API couldn't be read; shader-pack tweaks are off", e);
            }
        }
        SHADER_PACK_IN_USE = packInUse;
        SHADOW_PASS = shadowPass;
        CONFIG = config;
        SET_SHADERS = setShaders;
    }

    private IrisCompat() {
    }

    /** Whether a shader pack is drawing the world (it brings its own bloom and lighting). */
    public static boolean shaderPackInUse() {
        return ask(SHADER_PACK_IN_USE);
    }

    /** Whether this draw is for the shader pack's shadow map (seen from the sun, not the camera). */
    public static boolean renderingShadowPass() {
        return ask(SHADOW_PASS);
    }

    /** Turns the shader pack on or off, as the shader-pack screen does. Returns false when Iris isn't there. */
    public static boolean setShadersEnabled(boolean enabled) {
        if (CONFIG == null || SET_SHADERS == null) return false;
        try {
            SET_SHADERS.invoke(CONFIG.invoke(), enabled);
            return true;
        } catch (Throwable e) {
            FletcherTrestle.LOGGER.warn("Couldn't turn the shader pack {}", enabled ? "on" : "off", e);
            return false;
        }
    }

    private static boolean ask(MethodHandle handle) {
        if (handle == null) return false;
        try {
            return (boolean) handle.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }
}
