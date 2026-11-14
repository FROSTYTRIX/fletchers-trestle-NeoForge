package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * The black hole's glowing gas. Subclasses {@link RenderType} only to reach its protected state shards.
 *
 * <p>It's drawn with the shader vanilla uses for spider and enderman eyes, which ignores the world's light (and
 * which shader packs draw as emissive), and with premultiplied blending: the texture's colour is light added on
 * top, its alpha how much of what's behind it the gas hides. The void itself is a plain solid entity. Shader packs
 * force glowing things to add light only, so with one the cover is drawn on its own first ({@link #shade}).</p>
 */
public final class BlackHoleRenderTypes extends RenderType {

    private BlackHoleRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                 boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    private static final TransparencyStateShard PREMULTIPLIED = new TransparencyStateShard(
            "fletcherstrestle_premultiplied",
            () -> {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            },
            () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
            });

    private static final Function<ResourceLocation, RenderType> LIGHT = Util.memoize(texture -> create(
            "fletcherstrestle:black_hole_light",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, true, false))
                    .setTransparencyState(PREMULTIPLIED)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    private static final Function<ResourceLocation, RenderType> SHADE = Util.memoize(texture -> create(
            "fletcherstrestle:black_hole_shade",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(texture, true, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    /** Glowing gas painted by {@code texture} (premultiplied RGBA). */
    public static RenderType light(ResourceLocation texture) {
        return LIGHT.apply(texture);
    }

    /**
     * The gas hiding what's behind it, for shader packs, which only let glowing things add light: drawn in black
     * with the texture's alpha, as an ordinary translucent entity, before the {@link #light} on top.
     */
    public static RenderType shade(ResourceLocation texture) {
        return SHADE.apply(texture);
    }
}
