package net.frostytrix.fletcherstrestle.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/** Shows a Range Post's best scores floating above it, in their medals' colours, to anyone close by. */
public class RangePostRenderer implements BlockEntityRenderer<RangePostBlockEntity> {

    private static final double SHOW_WITHIN = 16.0;
    private static final float TEXT_SCALE = 0.02f;
    private static final int BACKGROUND = 0x40000000;

    private final Font font;

    public RangePostRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(RangePostBlockEntity post, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        List<RangePostBlockEntity.Best> best = post.getBest();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (best.isEmpty() || camera.distanceToSqr(Vec3.atCenterOf(post.getBlockPos())) > SHOW_WITHIN * SHOW_WITHIN) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5, 1.25 + best.size() * 0.22, 0.5);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        Matrix4f pose = poseStack.last().pose();
        for (int i = 0; i < best.size(); i++) {
            RangePostBlockEntity.Best b = best.get(i);
            Component line = Component.translatable("tournament.fletcherstrestle.best_line", i + 1, b.name(), b.score())
                    .withStyle(RangePostBlockEntity.medalColour(b.medal()));
            float x = -font.width(line) / 2.0f;
            float y = i * 11.0f;
            // The backing as a quad of its own and the text offset in front of it, as text displays do:
            // drawn in one plane, the two z-fight and letters drop out.
            VertexConsumer back = buffers.getBuffer(RenderType.textBackground());
            back.addVertex(pose, x - 1.0f, y - 1.0f, 0.0f).setColor(BACKGROUND).setLight(light);
            back.addVertex(pose, x - 1.0f, y + 9.0f, 0.0f).setColor(BACKGROUND).setLight(light);
            back.addVertex(pose, -x, y + 9.0f, 0.0f).setColor(BACKGROUND).setLight(light);
            back.addVertex(pose, -x, y - 1.0f, 0.0f).setColor(BACKGROUND).setLight(light);
            font.drawInBatch(line, x, y, 0xFFFFFFFF, false, pose, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(RangePostBlockEntity post) {
        return true;
    }
}
