package net.frostytrix.fletcherstrestle.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.Festive;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Crackiness;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the Bolt Warden in the wood it was built from, cracked as it takes
 * damage, with its eyes and heart glowing while it is on duty. At Christmas
 * it wears a nutcracker's uniform, painted over the wood: its head stays bare,
 * so each warden keeps its own wooden face.
 */
public class GarrisonGolemRenderer extends MobRenderer<GarrisonGolemEntity, GarrisonGolemModel> {

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();
    private static final ResourceLocation GLOW = texture("glow");
    private static final ResourceLocation NUTCRACKER = texture("nutcracker");
    private static final Map<Crackiness.Level, ResourceLocation> CRACKS = Map.of(
            Crackiness.Level.LOW, texture("crackiness_low"),
            Crackiness.Level.MEDIUM, texture("crackiness_medium"),
            Crackiness.Level.HIGH, texture("crackiness_high"));

    public GarrisonGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new GarrisonGolemModel(context.bakeLayer(GarrisonGolemModel.LAYER_LOCATION)), 0.5f);
        this.addLayer(new Nutcracker(this));
        this.addLayer(new Cracks(this));
        this.addLayer(new Glow(this));
        Festive.refresh();
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID,
                "textures/entity/garrison_golem/" + name + ".png");
    }

    /** The warden's look in one of {@link GarrisonGolemEntity#WOODS}. */
    public static ResourceLocation woodTexture(String wood) {
        return TEXTURES.computeIfAbsent(wood, GarrisonGolemRenderer::texture);
    }

    /** At Christmas, the nutcracker's uniform to draw over the wood; null the rest of the year. */
    @Nullable
    public static ResourceLocation paintTexture() {
        return Festive.christmas() ? NUTCRACKER : null;
    }

    /** Its cracks at this level, or null for none. */
    @Nullable
    public static ResourceLocation crackTexture(Crackiness.Level level) {
        return CRACKS.get(level);
    }

    @Override
    public ResourceLocation getTextureLocation(GarrisonGolemEntity golem) {
        return woodTexture(golem.getWood());
    }

    /** At Christmas, the nutcracker's uniform over the wood. Its clear texels, the head among them, show the wood. */
    private static class Nutcracker extends RenderLayer<GarrisonGolemEntity, GarrisonGolemModel> {
        Nutcracker(RenderLayerParent<GarrisonGolemEntity, GarrisonGolemModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, GarrisonGolemEntity golem,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            ResourceLocation paint = paintTexture();
            if (paint != null && !golem.isInvisible()) {
                renderColoredCutoutModel(getParentModel(), paint, poseStack, buffer, light, golem, -1);
            }
        }
    }

    /** Cracks in three stages, like the iron golem's, over whatever wood it is. */
    private static class Cracks extends RenderLayer<GarrisonGolemEntity, GarrisonGolemModel> {
        Cracks(RenderLayerParent<GarrisonGolemEntity, GarrisonGolemModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, GarrisonGolemEntity golem,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (golem.isInvisible()) return;
            ResourceLocation cracks = CRACKS.get(golem.getCrackiness());
            if (cracks != null) {
                renderColoredCutoutModel(getParentModel(), cracks, poseStack, buffer, light, golem, -1);
            }
        }
    }

    /** On duty, its eyes and the heart behind its porthole glow. */
    private static class Glow extends RenderLayer<GarrisonGolemEntity, GarrisonGolemModel> {
        Glow(RenderLayerParent<GarrisonGolemEntity, GarrisonGolemModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int light, GarrisonGolemEntity golem,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            byte state = golem.getGarrisonState();
            if (golem.isInvisible() || (state != GarrisonGolemEntity.ALERT && state != GarrisonGolemEntity.MANNING
                    && state != GarrisonGolemEntity.RELOADING)) {
                return;
            }
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(GLOW)),
                    0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
