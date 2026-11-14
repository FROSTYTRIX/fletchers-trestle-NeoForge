package net.frostytrix.fletcherstrestle.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.component.WardenData;
import net.frostytrix.fletcherstrestle.entity.client.GarrisonGolemModel;
import net.frostytrix.fletcherstrestle.garrison.WardenPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a picked-up Bolt Warden statue: the warden in its wood, cracks and pose,
 * scaled down so its two blocks fit the item's one. The item model JSON places
 * it in each view.
 */
public class WardenStatueItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final float SCALE = 0.5f;

    @Nullable
    private GarrisonGolemModel model;

    public WardenStatueItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        model = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffers, int light, int overlay) {
        if (model == null) {
            model = new GarrisonGolemModel(Minecraft.getInstance().getEntityModels()
                    .bakeLayer(GarrisonGolemModel.LAYER_LOCATION));
        }
        WardenData data = stack.getOrDefault(ModDataComponents.WARDEN.get(), WardenData.DEFAULT);
        WardenPose pose = poseOf(stack);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.0f, 0.5f);
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.translate(-0.5f, 0.0f, -0.5f);
        WardenStatueRenderer.draw(model, poseStack, buffers, light, overlay, Direction.NORTH, pose, data.wood(),
                Crackiness.GOLEM.byFraction(data.health() / WardenData.MAX_HEALTH), 0.0f);
        poseStack.popPose();
    }

    /** The pose the statue was picked up in, kept on the item like any block state. */
    private static WardenPose poseOf(ItemStack stack) {
        BlockItemStateProperties properties = stack.get(DataComponents.BLOCK_STATE);
        if (properties == null) return WardenPose.ATTENTION;
        EnumProperty<WardenPose> property = net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock.POSE;
        String value = properties.properties().get(property.getName());
        return value == null ? WardenPose.ATTENTION : property.getValue(value).orElse(WardenPose.ATTENTION);
    }
}
