package net.frostytrix.fletcherstrestle.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

import java.util.ServiceLoader;

/** What each loader supplies to the client, found through META-INF/services. Only the client loads this. */
public interface ClientPlatform {
    ClientPlatform INSTANCE = ServiceLoader.load(ClientPlatform.class).findFirst()
            .orElseThrow(() -> new IllegalStateException("No ClientPlatform for this loader"));

    /** A key binding that only acts in game, not in menus (NeoForge's key conflict context). */
    KeyMapping inGameKey(String name, InputConstants.Type type, int key, String category);

    /** The still texture a fluid is drawn with in a tank. */
    TextureAtlasSprite fluidSprite(LiquidStack fluid);

    /** The colour a fluid is tinted with in a tank, ARGB. */
    int fluidTint(LiquidStack fluid);

    /** A model baked on its own (not a block or item's), registered as an extra model by each loader. */
    BakedModel standaloneModel(ResourceLocation id);

    /** The mod's config screen, the one NeoForge's Mods screen or Fabric's Mod Menu opens. */
    Screen configScreen(Screen parent);
}
