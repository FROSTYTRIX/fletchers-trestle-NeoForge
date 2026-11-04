package net.frostytrix.fletcherstrestle;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/** The mod's id and logger, shared by both loaders. Each loader has its own entry point. */
public final class FletcherTrestle {
    public static final String MOD_ID = "fletcherstrestle";
    public static final Logger LOGGER = LogUtils.getLogger();

    private FletcherTrestle() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
