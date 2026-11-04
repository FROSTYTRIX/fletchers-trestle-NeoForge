package net.frostytrix.fletcherstrestle.client.model;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Item models made of stacked sprites, like item/generated but with any number of layers: each
 * layer is extruded on its own by vanilla's generator and tinted with its index, as NeoForge's
 * ItemLayerModel does (vanilla's generator stops at five layers).
 */
public final class LayeredItemModels {
    private static final ItemModelGenerator GENERATOR = new ItemModelGenerator();

    private LayeredItemModels() {
    }

    public static BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state,
                                  List<Material> layers) {
        List<BakedQuad> quads = new ArrayList<>();
        TextureAtlasSprite particle = null;
        for (int layer = 0; layer < layers.size(); layer++) {
            Material material = layers.get(layer);
            BlockModel single = new BlockModel(null, List.of(), Map.of("layer0", Either.left(material)), false,
                    BlockModel.GuiLight.FRONT, ItemTransforms.NO_TRANSFORMS, List.of());
            BakedModel baked = GENERATOR.generateBlockModel(spriteGetter, single).bake(baker, spriteGetter, state);
            if (particle == null) {
                particle = baked.getParticleIcon();
            }
            for (Direction side : SIDES) {
                for (BakedQuad quad : baked.getQuads(null, side, RandomSource.create())) {
                    quads.add(new BakedQuad(quad.getVertices(), layer, quad.getDirection(), quad.getSprite(), quad.isShade()));
                }
            }
        }
        return new Layered(ImmutableList.copyOf(quads), particle);
    }

    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST};

    /** The stacked layers, all unculled: an item has no neighbours to hide faces against. */
    private record Layered(List<BakedQuad> quads, @Nullable TextureAtlasSprite particle) implements BakedModel {
        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return false;
        }

        @Override
        public boolean usesBlockLight() {
            return false;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return particle;
        }

        @Override
        public ItemTransforms getTransforms() {
            return ItemTransforms.NO_TRANSFORMS;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
