package net.frostytrix.fletcherstrestle.client.model;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * A model JSON with {@code "loader": "fletcherstrestle:modular_loader"}: the modular bow, crossbow and
 * arrow, whose layers come from each stack's parts. Fabric bakes this; NeoForge goes through its
 * geometry loader, which bakes the same {@link ModularBakedModel}.
 */
public record ModularUnbakedModel(String basePath) implements UnbakedModel {
    public static final String LOADER = "fletcherstrestle:modular_loader";

    @Override
    public Collection<ResourceLocation> getDependencies() {
        return List.of();
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> resolver) {
    }

    @Override
    public BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state) {
        return new ModularBakedModel(baker, state, spriteGetter, basePath);
    }
}
