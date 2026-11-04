package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a pheasant: the bright cock or the brown hen, and a small chick. */
public class PheasantRenderer extends MobRenderer<PheasantEntity, PheasantModel> {

    private static final ResourceLocation COCK = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/pheasant/cock.png");
    private static final ResourceLocation HEN = ResourceLocation.fromNamespaceAndPath(
            FletcherTrestle.MOD_ID, "textures/entity/pheasant/hen.png");
    private static final float CHICK_SCALE = 0.5f;

    public PheasantRenderer(EntityRendererProvider.Context context) {
        super(context, new PheasantModel(context.bakeLayer(PheasantModel.LAYER_LOCATION)), 0.3f);
    }

    @Override
    public ResourceLocation getTextureLocation(PheasantEntity pheasant) {
        // Chicks wear the hen's brown until they grow up.
        return pheasant.isHen() || pheasant.isBaby() ? HEN : COCK;
    }

    @Override
    protected void scale(PheasantEntity pheasant, PoseStack poseStack, float partialTick) {
        if (pheasant.isBaby()) {
            poseStack.scale(CHICK_SCALE, CHICK_SCALE, CHICK_SCALE);
        }
    }
}
