package net.frostytrix.fletcherstrestle.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.custom.AntlerBlock;
import net.frostytrix.fletcherstrestle.block.entity.AntlerBlockEntity;
import net.frostytrix.fletcherstrestle.entity.client.AntlerItemModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * Draws set-down antlers with the antler item's own model. One antler is a shed:
 * lying on its side on the ground, or shown flat on a wall. A pair is a trophy
 * rack, both antlers on a felt-covered skull cap as they grew: standing out from
 * the wall, or set on the ground like a rack on a shelf. Wall antlers can have a
 * plaque behind them, in the wood they were backed with.
 */
public class AntlerRenderer implements BlockEntityRenderer<AntlerBlockEntity> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/antler_item.png");
    private static final float PX = 1.0f / 16.0f;
    /** How far the model's spread sits to one side of its burr, in model pixels. */
    private static final float SPREAD_CENTRE = 3.0f;
    /** How long the model is from burr to tip, in model pixels. */
    private static final float LENGTH = 13.0f;
    /** Half the model's thickness, in model pixels. */
    private static final float HALF_DEPTH = 1.1f;
    private static final float SINGLE_SCALE = 0.85f;
    private static final float RACK_SCALE = 0.68f;
    /** A rack's antlers: turned so the brow tines face out, splayed apart, and tipped forward off the cap, in degrees. */
    private static final float RACK_TURN = 60.0f;
    private static final float RACK_SPLAY = 10.0f;
    private static final float WALL_TILT = 35.0f;
    /** On the ground the rack rests back on its cap a little, as one set on a shelf does. */
    private static final float GROUND_TILT = 10.0f;
    /** Where each antler's burr sits on the skull cap, in model pixels. */
    private static final float BURR_X = 1.5f;
    private static final float BURR_Y = 3.0f;
    private static final float BURR_Z = 0.5f;
    /** Half the skull cap's depth, in model pixels. */
    private static final float CAP_HALF_DEPTH = 2.0f;
    /** A plaque's board and its raised panel, in pixels out from the wall. */
    private static final float BOARD = 1.0f;
    private static final float PANEL = 0.5f;

    private final ModelPart antler;
    private final ModelPart skullCap;

    public AntlerRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart root = context.bakeLayer(AntlerItemModel.LAYER_LOCATION);
        this.antler = root.getChild("antler");
        this.skullCap = root.getChild("skull_cap");
    }

    @Override
    public void render(AntlerBlockEntity mount, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockState state = mount.getBlockState();
        if (!(state.getBlock() instanceof AntlerBlock)) return;
        boolean pair = state.getValue(AntlerBlock.ANTLERS) > 1;
        Direction facing = state.getValue(AntlerBlock.FACING);
        VertexConsumer bone = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        poseStack.pushPose();
        // Block centre, turned so local +z points out of the wall (or toward the facing on the ground).
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        if (state.getValue(AntlerBlock.FACE) == AttachFace.WALL) {
            renderWall(mount, pair, poseStack, buffers, bone, light, overlay);
        } else {
            renderFloor(pair, poseStack, bone, light, overlay);
        }
        poseStack.popPose();
    }

    private void renderWall(AntlerBlockEntity mount, boolean pair, PoseStack poseStack, MultiBufferSource buffers,
                            VertexConsumer bone, int light, int overlay) {
        ItemStack plaque = mount.getPlaque();
        float standOff = 0.0f;
        if (!plaque.isEmpty() && plaque.getItem() instanceof BlockItem planks) {
            BlockState wood = planks.getBlock().defaultBlockState();
            board(poseStack, buffers, wood, light, overlay, -6, 1.5f, 12, 13, 0, BOARD);
            board(poseStack, buffers, wood, light, overlay, -4.5f, 3, 9, 10, BOARD, PANEL);
            standOff = BOARD + PANEL;
        }
        if (pair) {
            // The cap sits flat against the wall or plaque; only the antlers lean out from it.
            rack(poseStack, bone, light, overlay, -0.5f + 1.5f * PX,
                    -0.5f + (standOff + CAP_HALF_DEPTH * RACK_SCALE) * PX, 0.0f, WALL_TILT);
        } else {
            float z = -0.5f + (standOff + HALF_DEPTH * SINGLE_SCALE) * PX;
            drawAntler(poseStack, bone, light, overlay, -SPREAD_CENTRE * SINGLE_SCALE * PX, -0.5f + 2.0f * PX, z,
                    0.0f, SINGLE_SCALE, false);
        }
    }

    private void renderFloor(boolean pair, PoseStack poseStack, VertexConsumer bone, int light, int overlay) {
        if (pair) {
            // Set down like a rack on a shelf, facing whoever placed it.
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
            rack(poseStack, bone, light, overlay, -0.5f, 0.0f, GROUND_TILT, 0.0f);
            return;
        }
        // Lying on its side, its front to the sky, the beam pointing away from where it was set down from.
        poseStack.translate(0.0f, -0.5f + HALF_DEPTH * SINGLE_SCALE * PX, 0.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
        drawAntler(poseStack, bone, light, overlay, -SPREAD_CENTRE * SINGLE_SCALE * PX,
                -LENGTH * SINGLE_SCALE * 0.5f * PX, 0.0f, 0.0f, SINGLE_SCALE, false);
    }

    /**
     * A pair on its skull cap, the cap's base at (0, y, z), front toward +z, the
     * whole rack tipped back by {@code rackTilt} and the antlers forward off the
     * cap by {@code antlerTilt}. Each antler grows from the cap as on a buck:
     * turned so its brow tine points forward, splayed out to its own side, the
     * left one mirroring the right.
     */
    private void rack(PoseStack poseStack, VertexConsumer bone, int light, int overlay, float y, float z,
                      float rackTilt, float antlerTilt) {
        float s = RACK_SCALE;
        poseStack.pushPose();
        poseStack.translate(0.0f, y, z);
        poseStack.mulPose(Axis.XP.rotationDegrees(-rackTilt));
        poseStack.pushPose();
        poseStack.scale(s, -s, -s);
        skullCap.render(poseStack, bone, light, overlay);
        poseStack.popPose();
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(side * BURR_X * s * PX, BURR_Y * s * PX, BURR_Z * s * PX);
            poseStack.mulPose(Axis.XP.rotationDegrees(antlerTilt));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-side * RACK_SPLAY));
            poseStack.mulPose(Axis.YP.rotationDegrees(side * RACK_TURN));
            poseStack.scale(side * s, -s, -s);
            antler.render(poseStack, bone, light, overlay);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    /** One antler with its burr at (x, y, z), front toward +z, tilted by {@code lean} degrees, mirrored if asked. */
    private void drawAntler(PoseStack poseStack, VertexConsumer bone, int light, int overlay,
                            float x, float y, float z, float lean, float scale, boolean mirrored) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(lean));
        // The model is y down and faces -z; a mirrored one is flipped left to right.
        poseStack.scale(mirrored ? -scale : scale, -scale, -scale);
        antler.render(poseStack, bone, light, overlay);
        poseStack.popPose();
    }

    /** A plank board against the wall: x and y from the block's centre line and floor, z out from the wall, in pixels. */
    private static void board(PoseStack poseStack, MultiBufferSource buffers, BlockState wood, int light, int overlay,
                              float x, float y, float width, float height, float z, float depth) {
        poseStack.pushPose();
        poseStack.translate(x * PX, -0.5f + y * PX, -0.5f + z * PX);
        poseStack.scale(width * PX, height * PX, depth * PX);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(wood, poseStack, buffers, light, overlay);
        poseStack.popPose();
    }
}
