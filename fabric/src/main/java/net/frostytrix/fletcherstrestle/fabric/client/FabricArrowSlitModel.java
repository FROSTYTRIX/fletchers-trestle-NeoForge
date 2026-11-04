package net.frostytrix.fletcherstrestle.fabric.client;

import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity;
import net.frostytrix.fletcherstrestle.client.model.ArrowSlitDisguise;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * The arrow slit wearing the block it's disguised as, on Fabric's renderer: the disguise is read
 * from the block entity, and its quads drawn in the disguise's own render layer (NeoForge does
 * the same through model data and its chunk render types).
 */
public class FabricArrowSlitModel extends ForwardingBakedModel {
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST, null};

    public FabricArrowSlitModel(BakedModel slit) {
        this.wrapped = slit;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos, Supplier<RandomSource> random,
                               RenderContext context) {
        BlockState mimic = level.getBlockEntity(pos) instanceof ArrowSlitBlockEntity slit && slit.hasMimic()
                ? slit.getMimic() : null;
        Renderer renderer = RendererAccess.INSTANCE.getRenderer();
        RenderMaterial material = mimic == null
                ? renderer.materialFinder().find()
                : renderer.materialFinder().blendMode(BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(mimic))).find();
        QuadEmitter emitter = context.getEmitter();
        for (Direction side : SIDES) {
            for (BakedQuad quad : ArrowSlitDisguise.quads(wrapped.getQuads(state, side, random.get()), mimic, random.get())) {
                emitter.fromVanilla(quad, material, side);
                emitter.emit();
            }
        }
    }
}
