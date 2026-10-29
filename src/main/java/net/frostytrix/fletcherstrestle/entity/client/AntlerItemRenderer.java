package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the antler item in 3D: {@link AntlerItemModel}, a buck's antler built
 * at item size, seen side-on so the brow tine and the upper tine show.
 */
public class AntlerItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/antler_item.png");
    /** Where its base sits in the slot, and how far its spread is offset to centre it. */
    private static final float BASE_HEIGHT = 1.5f / 16.0f;
    private static final float CENTRE_SHIFT = 3.0f / 16.0f;

    @Nullable
    private ModelPart antler;

    public AntlerItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        antler = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffers, int light, int overlay) {
        if (antler == null) {
            antler = Minecraft.getInstance().getEntityModels().bakeLayer(AntlerItemModel.LAYER_LOCATION)
                    .getChild("antler");
        }
        poseStack.pushPose();
        poseStack.translate(0.5f - CENTRE_SHIFT, BASE_HEIGHT, 0.5f);
        // Item space is y up; the model is y down and faces -z.
        poseStack.scale(1.0f, -1.0f, -1.0f);
        antler.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
        poseStack.popPose();
    }
}
