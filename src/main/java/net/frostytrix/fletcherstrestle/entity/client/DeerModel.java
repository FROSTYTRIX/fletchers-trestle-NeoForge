package net.frostytrix.fletcherstrestle.entity.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A deer: long legs, a raised neck, big ears, and antlers on a buck.
 *
 * <p>Animation: a walk in diagonal pairs that turns into a bounding gallop, the
 * head lowered to graze or raised to watch, ears that twitch, and the white tail
 * flagged up while it runs.</p>
 */
public class DeerModel extends HierarchicalModel<DeerEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "deer"), "main");

    /**
     * Where each leg is in the cycle when a stride starts: left hind, left fore,
     * right hind, right fore. The walk is four even beats, hind then fore down
     * one side, then the other; the gallop sets the hinds down close together,
     * then the fores.
     */
    private static final float[] WALK_BEAT = {0.0f, 0.25f, 0.5f, 0.75f};
    private static final float[] GALLOP_BEAT = {0.0f, 0.42f, 0.08f, 0.5f};
    /** Share of a stride each foot spends on the ground: most of a walk, little of a gallop. */
    private static final float WALK_DUTY = 0.62f;
    private static final float GALLOP_DUTY = 0.36f;
    /** How far the legs reach either way, walking and galloping. */
    private static final float WALK_REACH = 0.4f;
    private static final float GALLOP_REACH = 0.9f;
    /** How much of its reach a hind leg brings forward. */
    private static final float HIND_REACH_FORWARD = 0.7f;
    /** Ground speed, in blocks a tick, at which the walk is in full swing. */
    private static final float FULL_WALK = 0.05f;
    /** The tail raised as a flag, against its resting hang. */
    private static final float TAIL_FLAG = -1.5f;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightAntler;
    private final ModelPart leftAntler;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontShin;
    private final ModelPart leftFrontShin;
    private final ModelPart rightHindShin;
    private final ModelPart leftHindShin;

    public DeerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.upperNeck = neck.getChild("upper_neck");
        this.head = upperNeck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightAntler = head.getChild("right_antler");
        this.leftAntler = head.getChild("left_antler");
        this.tail = body.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontShin = rightFrontLeg.getChild("right_front_shin");
        this.leftFrontShin = leftFrontLeg.getChild("left_front_shin");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
    }

    public static LayerDefinition createBodyLayer() {
        // model parts: begin
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -4.0F, -6.0F, 6.0F, 7.0F, 13.0F)
                .texOffs(0, 20).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 7.0F, 5.0F)
                .texOffs(34, 20).addBox(-3.5F, -5.0F, 3.0F, 7.0F, 6.0F, 5.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-2.0F, -6.0F, -3.0F, 4.0F, 7.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -6.5F, 0.75F, 0.0F, 0.0F));
        PartDefinition upperNeck = neck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                .texOffs(20, 20).addBox(-1.5F, -6.0F, -2.0F, 3.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, -0.2F, -0.45F, 0.0F, 0.0F));
        PartDefinition head = upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 4.0F, 4.0F)
                .texOffs(16, 43).addBox(-1.5F, -1.9F, -5.5F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(44, 51).addBox(-4.0F, -1.5F, 0.0F, 4.0F, 3.0F, 0.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offsetAndRotation(-1.8F, -2.6F, 0.8F, 0.0F, 0.5F, 0.45F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(20, 51).addBox(0.0F, -1.5F, 0.0F, 4.0F, 3.0F, 0.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offsetAndRotation(1.8F, -2.6F, 0.8F, 0.0F, -0.5F, -0.45F));
        PartDefinition rightAntler = head.addOrReplaceChild("right_antler", CubeListBuilder.create()
                .texOffs(50, 43).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(-1.2F, -2.6F, -0.5F, -0.3F, 0.0F, -0.3F));
        PartDefinition rightBrow = rightAntler.addOrReplaceChild("right_brow", CubeListBuilder.create()
                .texOffs(12, 51).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, 1.0F, 0.0F, 0.0F));
        PartDefinition rightUpper = rightAntler.addOrReplaceChild("right_upper", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.55F, 0.0F, -0.25F));
        PartDefinition rightTine = rightUpper.addOrReplaceChild("right_tine", CubeListBuilder.create()
                .texOffs(16, 51).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 1.0F, 0.0F, 0.0F));
        PartDefinition leftAntler = head.addOrReplaceChild("left_antler", CubeListBuilder.create()
                .texOffs(46, 43).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(1.2F, -2.6F, -0.5F, -0.3F, 0.0F, 0.3F));
        PartDefinition leftBrow = leftAntler.addOrReplaceChild("left_brow", CubeListBuilder.create()
                .texOffs(4, 51).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, 1.0F, 0.0F, 0.0F));
        PartDefinition leftUpper = leftAntler.addOrReplaceChild("left_upper", CubeListBuilder.create()
                .texOffs(60, 43).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.55F, 0.0F, 0.25F));
        PartDefinition leftTine = leftUpper.addOrReplaceChild("left_tine", CubeListBuilder.create()
                .texOffs(8, 51).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 1.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(54, 43).addBox(-1.0F, -0.5F, -0.5F, 2.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 7.6F, 0.4F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(44, 32).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offset(-1.6F, 12.0F, -5.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                .texOffs(38, 43).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                .texOffs(52, 51).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.12F, 0.0F, 0.12F)),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(14, 32).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 7.0F, 4.0F),
                PartPose.offset(-1.8F, 10.0F, 5.5F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                .texOffs(52, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                .texOffs(0, 56).addBox(-1.0F, 7.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.12F, 0.0F, 0.12F)),
                PartPose.offset(0.0F, 6.0F, 0.5F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                .texOffs(28, 32).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offset(1.6F, 12.0F, -5.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                .texOffs(30, 43).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                .texOffs(28, 51).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.12F, 0.0F, 0.12F)),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 7.0F, 4.0F),
                PartPose.offset(1.8F, 10.0F, 5.5F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                .texOffs(36, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                .texOffs(36, 51).addBox(-1.0F, 7.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.12F, 0.0F, 0.12F)),
                PartPose.offset(0.0F, 6.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
        // model parts: end
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DeerEntity deer, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - deer.tickCount;
        float graze = deer.grazeAmount(partial);
        float alert = deer.alertness(partial);
        float stride = deer.stride(partial);
        float gallop = deer.gallop(partial);
        float amount = Mth.clamp(deer.pace(partial) / FULL_WALK, 0.0f, 1.0f);

        // Legs: each foot plants ahead and sweeps back along the ground, then
        // lifts, folds and swings forward again. The cycle runs on the ground
        // actually covered, so the hooves never skate.
        float duty = Mth.lerp(gallop, WALK_DUTY, GALLOP_DUTY);
        float reach = Mth.lerp(gallop, WALK_REACH, GALLOP_REACH) * amount;
        ModelPart[] legs = {leftHindLeg, leftFrontLeg, rightHindLeg, rightFrontLeg};
        ModelPart[] shins = {leftHindShin, leftFrontShin, rightHindShin, rightFrontShin};
        for (int i = 0; i < 4; i++) {
            float f = fraction(stride + Mth.lerp(gallop, WALK_BEAT[i], GALLOP_BEAT[i]));
            boolean fore = i % 2 == 1;
            float swing = step(f, duty);
            // A hind leg reaches less far forward, so it doesn't tangle with the forelegs.
            legs[i].xRot = reach * swing * (!fore && swing < 0.0f ? HIND_REACH_FORWARD : 1.0f);
            // Folded only in the swing, straight to land: a foreleg's knee folds the
            // hoof back, a hind leg's hock tucks it forward.
            float fold = f < duty ? 0.0f : Mth.sin(Mth.PI * (f - duty) / (1.0f - duty)) * amount;
            shins[i].xRot = fore ? fold * Mth.lerp(gallop, 0.7f, 1.4f) : -fold * Mth.lerp(gallop, 0.5f, 0.8f);
        }
        // Galloping, the whole deer leaves the ground in the gathered leap after
        // the forelegs push away, and pitches nose-up as the hinds drive.
        float leap = Mth.sin(Mth.TWO_PI * (fraction(stride) + 0.31f));
        root.y -= Math.max(0.0f, leap) * 1.6f * gallop;
        body.xRot += Mth.sin(Mth.TWO_PI * (fraction(stride) - 0.1f)) * 0.08f * gallop;
        // Walking, the head nods with each fore step.
        neck.xRot += Mth.sin(Mth.TWO_PI * 2.0f * fraction(stride)) * 0.05f * amount * (1.0f - gallop);

        // Head: looks around through neck and head together; reaches forward at a
        // gallop, drops to the grass to graze, comes up straight when it watches.
        float look = netHeadYaw * Mth.DEG_TO_RAD * 0.4f * (1.0f - graze);
        neck.yRot += look * 0.5f;
        upperNeck.yRot += look * 0.5f;
        head.yRot += look;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6f * (1.0f - graze);
        // Grazing swings the neck down and forward and turns the face to the
        // ground, the muzzle on the grass ahead of the forelegs; it nods as it chews.
        neck.xRot += 0.3f * gallop + 1.85f * graze;
        upperNeck.xRot += 0.1f * gallop + 0.1f * graze;
        head.xRot += -0.8f * graze + Mth.sin(ageInTicks * 0.8f) * 0.07f * graze;
        // Watching: the neck straightens up and the face comes level; at a gallop
        // the head reaches forward instead.
        float watch = alert * (1.0f - gallop);
        neck.xRot -= 0.35f * watch;
        head.xRot += 0.15f * watch;

        // Ears: forward when watching, an idle twitch now and then.
        float earForward = 0.45f * alert;
        rightEar.yRot += earForward;
        leftEar.yRot -= earForward;
        float twitch = (ageInTicks + deer.getId() * 13) % 90.0f;
        if (twitch < 6.0f) {
            float flick = Mth.sin(twitch / 6.0f * Mth.PI) * 0.3f;
            if (deer.getId() % 2 == 0) rightEar.zRot += flick;
            else leftEar.zRot -= flick;
        }

        // Tail: hangs and sways; flagged straight up while it runs from something.
        float flag = alert * Math.max(gallop, amount);
        tail.xRot = Mth.lerp(flag, tail.xRot, TAIL_FLAG);
        tail.yRot = Mth.sin(ageInTicks * 0.25f) * 0.1f * (1.0f - flag);

        boolean antlers = deer.isBuck() && !deer.isBaby();
        rightAntler.visible = antlers;
        leftAntler.visible = antlers;
    }

    /**
     * A leg's swing through one stride, from -1 (reaching forward) to 1 (back):
     * on the ground it sweeps back at an even pace, in the air it comes forward
     * faster, eased at both ends.
     */
    private static float step(float f, float duty) {
        if (f < duty) {
            return -1.0f + 2.0f * f / duty;
        }
        float s = (f - duty) / (1.0f - duty);
        return 1.0f - 2.0f * s * s * (3.0f - 2.0f * s);
    }

    private static float fraction(float x) {
        return x - Mth.floor(x);
    }
}
