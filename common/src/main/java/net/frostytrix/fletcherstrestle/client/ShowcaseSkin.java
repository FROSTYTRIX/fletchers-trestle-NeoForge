package net.frostytrix.fletcherstrestle.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The skin the player wears in the showcase videos (development only). Dev runs play
 * offline, so they never get a real skin: {@code -Pskin=<png>} (or run/showcase/skin.png)
 * puts one on the local player, arms and all. Slim or wide is read from the image.
 */
public final class ShowcaseSkin {
    private static final String PROPERTY = "fletcherstrestle.showcase.skin";

    @Nullable
    private static PlayerSkin skin;
    private static boolean loaded;

    private ShowcaseSkin() {
    }

    /** The showcase skin, or null when none was given (always, outside development). */
    @Nullable
    public static PlayerSkin get() {
        if (loaded) return skin;
        loaded = true;
        String path = System.getProperty(PROPERTY);
        if (path == null || !Services.PLATFORM.isDevelopment()) return null;
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                FletcherTrestle.LOGGER.warn("[showcase] skin {} is {}x{}, not 64x64", path, image.getWidth(), image.getHeight());
                image.close();
                return null;
            }
            // a slim skin leaves the outer column of each arm empty
            boolean slim = (image.getPixelRGBA(54, 20) >>> 24) == 0;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "showcase/skin");
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            skin = new PlayerSkin(id, null, null, null, slim ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE, false);
            FletcherTrestle.LOGGER.info("[showcase] wearing {} ({})", path, slim ? "slim" : "wide");
        } catch (IOException e) {
            FletcherTrestle.LOGGER.warn("[showcase] couldn't read skin {}", path, e);
        }
        return skin;
    }
}
