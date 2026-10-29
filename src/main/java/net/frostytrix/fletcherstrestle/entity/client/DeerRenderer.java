package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a deer, and a spotted fawn at a little over half the size. */
public class DeerRenderer extends MobRenderer<DeerEntity, DeerModel> {

    private static final ResourceLocation ADULT = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/deer/deer.png");
    private static final ResourceLocation FAWN = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/deer/fawn.png");
    private static final float FAWN_SCALE = 0.55f;

    public DeerRenderer(EntityRendererProvider.Context context) {
        super(context, new DeerModel(context.bakeLayer(DeerModel.LAYER_LOCATION)), 0.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(DeerEntity deer) {
        return deer.isBaby() ? FAWN : ADULT;
    }

    @Override
    protected void scale(DeerEntity deer, PoseStack poseStack, float partialTick) {
        if (deer.isBaby()) {
            poseStack.scale(FAWN_SCALE, FAWN_SCALE, FAWN_SCALE);
        }
    }
}
