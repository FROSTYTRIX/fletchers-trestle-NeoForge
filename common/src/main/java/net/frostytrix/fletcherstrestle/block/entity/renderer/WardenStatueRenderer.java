package net.frostytrix.fletcherstrestle.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.entity.client.GarrisonGolemModel;
import net.frostytrix.fletcherstrestle.entity.client.GarrisonGolemRenderer;
import net.frostytrix.fletcherstrestle.garrison.WardenPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Draws a Bolt Warden statue: the warden's own model, in its wood and cracks
 * (and at Christmas its nutcracker uniform), held in the statue's pose. Both
 * halves are drawn from the lower one.
 */
public class WardenStatueRenderer implements BlockEntityRenderer<WardenStatueBlockEntity> {

    private final GarrisonGolemModel model;

    public WardenStatueRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new GarrisonGolemModel(context.bakeLayer(GarrisonGolemModel.LAYER_LOCATION));
    }

    @Override
    public void render(WardenStatueBlockEntity statue, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockState state = statue.getBlockState();
        if (!state.hasProperty(WardenStatueBlock.POSE)) return;
        draw(model, poseStack, buffers, light, overlay, state.getValue(WardenStatueBlock.FACING),
                state.getValue(WardenStatueBlock.POSE), statue.getWood(), statue.getCrackiness(), statue.keyAngle(partialTick));
    }

    /**
     * The warden standing on the block below {@code poseStack}'s origin and
     * facing {@code facing}, as the living warden's renderer places it.
     */
    public static void draw(GarrisonGolemModel model, PoseStack poseStack, MultiBufferSource buffers, int light,
                            int overlay, Direction facing, WardenPose pose, String wood, Crackiness.Level cracks,
                            float keyAngle) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - facing.toYRot()));
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0, -1.501, 0.0);
        model.setupStatue(pose, keyAngle);
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(
                GarrisonGolemRenderer.woodTexture(wood))), light, overlay);
        ResourceLocation paint = GarrisonGolemRenderer.paintTexture();
        if (paint != null) {
            model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(paint)), light, overlay);
        }
        ResourceLocation crackTexture = GarrisonGolemRenderer.crackTexture(cracks);
        if (crackTexture != null) {
            model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(crackTexture)), light, overlay);
        }
        poseStack.popPose();
    }

    /** Overrides NeoForge's getRenderBoundingBox (no @Override: vanilla has no such method): it's two blocks tall. */
    public AABB getRenderBoundingBox(WardenStatueBlockEntity statue) {
        return new AABB(statue.getBlockPos()).expandTowards(0.0, 1.5, 0.0).inflate(0.25);
    }
}
