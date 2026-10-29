package net.frostytrix.fletcherstrestle.entity.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * The antler item's model: a buck's antler, branched like the one on the deer
 * but built to be looked at up close, with a thicker beam that tapers to the
 * tip and a knobbly burr. Drawn by {@link AntlerItemRenderer}.
 */
public final class AntlerItemModel {
    private AntlerItemModel() {
    }

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "antler_item"), "main");

    public static LayerDefinition createLayer() {
        // model parts: begin
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition antler = root.addOrReplaceChild("antler", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.1F, 0.0F, 0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition beam = antler.addOrReplaceChild("beam", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.42F));
        PartDefinition beamUpper = beam.addOrReplaceChild("beam_upper", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, 0.0F, 0.0F, 0.42F));
        PartDefinition beamTip = beamUpper.addOrReplaceChild("beam_tip", CubeListBuilder.create()
                .texOffs(20, 16).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F, 0.0F, 0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, 0.0F, 0.0F, -0.55F));
        PartDefinition browTine = beam.addOrReplaceChild("brow_tine", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.1F, 0.0F, 0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, 0.0F, 0.0F, -1.05F));
        PartDefinition secondTine = beamUpper.addOrReplaceChild("second_tine", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.05F, 0.0F, 0.05F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        PartDefinition skullCap = root.addOrReplaceChild("skull_cap", CubeListBuilder.create()
                .texOffs(0, 9).addBox(-2.5F, -3.0F, -2.0F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
        // model parts: end
    }
}
