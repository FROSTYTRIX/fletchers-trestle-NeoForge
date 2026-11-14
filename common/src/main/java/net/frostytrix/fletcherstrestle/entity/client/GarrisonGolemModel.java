package net.frostytrix.fletcherstrestle.entity.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.garrison.WardenPose;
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
 * The Bolt Warden: a wooden toy soldier in a shako, with a clockwork heart
 * behind a brass porthole and a wind-up key in its back.
 *
 * <p>Animation: a stiff toy march that loosens into a run,
 * the key and heart turning with how busy it is, and the poses for tinkering,
 * aiming, cranking a reload, recoil, flinching, saluting and the out-of-ammo
 * shrug.</p>
 *
 * <p>Its statues hold one of the {@link WardenPose}s ({@link #setupStatue}); a
 * warden running down slumps into the run-down one, and a warden just wound
 * comes out of its statue's pose.</p>
 */
public class GarrisonGolemModel extends HierarchicalModel<GarrisonGolemEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "garrison_golem"), "main");

    /** Leg length in model pixels, for how far the hips drop as a stiff leg swings out. */
    private static final float LEG_LENGTH = 10.0f;
    /** The salute: right elbow out to the side, hand folded in to the brow under the peak. */
    private static final float SALUTE_ARM_X = -0.8f;
    private static final float SALUTE_ARM_Y = 1.0f;
    private static final float SALUTE_ARM_Z = 2.0f;
    private static final float SALUTE_FOREARM_X = -2.2f;
    private static final float SALUTE_FOREARM_Z = -2.4f;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart heart;
    private final ModelPart keyBow;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;
    /** The parts the poses move, and room to keep their angles and heights while blending. */
    private final ModelPart[] joints;
    private final float[] saved;

    public GarrisonGolemModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.heart = body.getChild("heart");
        this.keyBow = body.getChild("key").getChild("key_bow");
        ModelPart yoke = body.getChild("yoke");
        this.head = yoke.getChild("head");
        this.rightArm = yoke.getChild("right_arm");
        this.rightForearm = rightArm.getChild("right_forearm");
        this.leftArm = yoke.getChild("left_arm");
        this.leftForearm = leftArm.getChild("left_forearm");
        this.rightLeg = root.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftLeg = root.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
        this.joints = new ModelPart[]{body, head, rightArm, rightForearm, leftArm, leftForearm,
                rightLeg, rightShin, leftLeg, leftShin};
        this.saved = new float[joints.length * 4];
    }

    public static LayerDefinition createBodyLayer() {
        // model parts: begin
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 8.0F, 6.0F)
                .texOffs(0, 14).addBox(-4.0F, -8.0F, -2.0F, 8.0F, 8.0F, 4.0F, new CubeDeformation(0.0F, -0.02F, 0.0F))
                .texOffs(0, 34).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.3F, 0.3F, 0.3F))
                .texOffs(30, 41).addBox(-4.0F, -2.0F, -2.0F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.3F, 0.28F, 0.3F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition heart = body.addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(30, 52).addBox(-2.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.25F))
                .texOffs(40, 47).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.27F)),
                PartPose.offset(0.0F, -5.0F, -2.6F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(24, 52).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, -4.5F, 3.0F));
        PartDefinition keyBow = key.addOrReplaceChild("key_bow", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-3.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F)
                .texOffs(8, 52).addBox(0.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F)
                .texOffs(46, 52).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition yoke = body.addOrReplaceChild("yoke", CubeListBuilder.create()
                .texOffs(12, 26).addBox(-8.0F, -3.0F, -2.0F, 16.0F, 3.0F, 4.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));
        PartDefinition head = yoke.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(40, 52).addBox(-1.0F, -3.0F, -4.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(24, 14).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.3F, 0.3F, 0.3F))
                .texOffs(16, 52).addBox(-1.0F, -6.3F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition visor = head.addOrReplaceChild("visor", CubeListBuilder.create()
                .texOffs(44, 47).addBox(-3.0F, -0.5F, -2.5F, 6.0F, 1.0F, 3.0F, new CubeDeformation(0.3F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.0F, -3.3F, 0.2F, 0.0F, 0.0F));
        PartDefinition rightArm = yoke.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offset(-6.0F, 0.0F, 0.0F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(32, 47).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(12, 47).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition leftArm = yoke.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(48, 14).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offset(6.0F, 0.0F, 0.0F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(24, 47).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(0, 47).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(36, 34).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.offset(-2.0F, 14.0F, 0.0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create()
                .texOffs(22, 41).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(0, 41).addBox(-1.5F, 4.0F, -2.5F, 3.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(24, 34).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.offset(2.0F, 14.0F, 0.0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create()
                .texOffs(14, 41).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(48, 34).addBox(-1.5F, 4.0F, -2.5F, 3.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
        // model parts: end
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GarrisonGolemEntity golem, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - golem.tickCount;
        float run = golem.runAmount(partial);
        float aim = golem.aimAmount(partial);
        float crank = golem.crankAmount(partial);
        float tinker = golem.tinkerAmount(partial);

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        // The march: stiff legs from the hip, the hips dipping as they swing
        // out, a toy's side-to-side waddle. Running bends the knees and elbows.
        float phase = limbSwing * 0.6662f;
        float amount = Math.min(limbSwingAmount, 1.0f);
        float swing = Mth.cos(phase) * amount * Mth.lerp(run, 0.75f, 1.0f);
        float knee = amount * Mth.lerp(run, 0.25f, 1.2f);
        rightLeg.xRot = swing;
        leftLeg.xRot = -swing;
        rightShin.xRot = Math.max(0.0f, Mth.sin(phase)) * knee;
        leftShin.xRot = Math.max(0.0f, -Mth.sin(phase)) * knee;
        float dip = LEG_LENGTH * (1.0f - Mth.cos(swing)) * Mth.lerp(run, 0.8f, 0.5f);
        body.y += dip;
        rightLeg.y += dip;
        leftLeg.y += dip;
        body.zRot = Mth.sin(phase) * 0.07f * amount * (1.0f - run);
        body.yRot = Mth.cos(phase) * 0.08f * amount;
        body.xRot = 0.3f * run;
        head.xRot -= 0.22f * run;

        float armSwing = swing * Mth.lerp(run, 0.8f, 1.1f);
        rightArm.xRot = -armSwing;
        leftArm.xRot = armSwing;
        rightForearm.xRot = -0.15f * amount - 1.0f * run;
        leftForearm.xRot = -0.15f * amount - 1.0f * run;

        // Standing still, it ticks: the head twitches each half-second.
        float still = (1.0f - amount) * (1.0f - aim) * (1.0f - tinker);
        float tock = ((int) (ageInTicks / 10.0f) & 1) == 0 ? 1.0f : -1.0f;
        head.zRot += tock * 0.035f * still;

        float spin = golem.keyAngle(partial);
        keyBow.zRot = spin;
        heart.zRot = -spin * 0.75f;

        if (tinker > 0.0f) {
            body.xRot += 0.25f * tinker;
            head.xRot += 0.35f * tinker;
            head.zRot += Mth.sin(ageInTicks * 0.05f) * 0.15f * tinker;
            rightArm.xRot = Mth.lerp(tinker, rightArm.xRot, -1.0f);
            leftArm.xRot = Mth.lerp(tinker, leftArm.xRot, -0.9f);
            rightArm.yRot = Mth.lerp(tinker, rightArm.yRot, -0.25f);
            leftArm.yRot = Mth.lerp(tinker, leftArm.yRot, 0.25f);
            rightForearm.xRot = Mth.lerp(tinker, rightForearm.xRot, -0.9f + Mth.sin(ageInTicks * 0.8f) * 0.25f);
            leftForearm.xRot = Mth.lerp(tinker, leftForearm.xRot, -0.8f + Mth.sin(ageInTicks * 0.6f + 1.0f) * 0.2f);
        }

        if (aim > 0.0f) {
            // Both hands out to the crossbow's stock; the left one steadies it.
            body.xRot += 0.1f * aim;
            rightArm.xRot = Mth.lerp(aim, rightArm.xRot, -1.62f);
            rightArm.yRot = Mth.lerp(aim, rightArm.yRot, -0.22f);
            rightForearm.xRot = Mth.lerp(aim, rightForearm.xRot, -0.05f);
            leftArm.xRot = Mth.lerp(aim, leftArm.xRot, -1.4f);
            leftArm.yRot = Mth.lerp(aim, leftArm.yRot, 0.38f);
            leftForearm.xRot = Mth.lerp(aim, leftForearm.xRot, -0.3f);
        }

        if (crank > 0.0f) {
            // The right hand works the reload crank round and round.
            float turn = ageInTicks * 0.7f;
            rightArm.xRot = Mth.lerp(crank, rightArm.xRot, -1.1f + Mth.sin(turn) * 0.35f);
            rightArm.zRot = Mth.lerp(crank, rightArm.zRot, Mth.cos(turn) * 0.22f);
            rightForearm.xRot = Mth.lerp(crank, rightForearm.xRot, -0.9f + Mth.cos(turn) * 0.35f);
            body.y += Mth.sin(turn * 2.0f) * 0.15f * crank;
        }

        float recoil = golem.recoilAmount(partial);
        if (recoil > 0.0f) {
            body.xRot -= 0.18f * recoil;
            head.xRot -= 0.1f * recoil;
            rightArm.xRot += 0.25f * recoil;
            leftArm.xRot += 0.25f * recoil;
        }

        float flinch = golem.flinchAmount(partial);
        if (flinch > 0.0f) {
            // Arms up over its face, ducking away.
            body.xRot -= 0.3f * flinch;
            body.y += 1.0f * flinch;
            head.xRot += 0.3f * flinch;
            rightArm.xRot = Mth.lerp(flinch, rightArm.xRot, -2.3f);
            leftArm.xRot = Mth.lerp(flinch, leftArm.xRot, -2.3f);
            rightArm.yRot = Mth.lerp(flinch, rightArm.yRot, -0.5f);
            leftArm.yRot = Mth.lerp(flinch, leftArm.yRot, 0.5f);
            rightForearm.xRot = Mth.lerp(flinch, rightForearm.xRot, -1.2f);
            leftForearm.xRot = Mth.lerp(flinch, leftForearm.xRot, -1.2f);
        }

        float salute = golem.saluteAmount(partial);
        if (salute > 0.0f) {
            rightArm.xRot = Mth.lerp(salute, rightArm.xRot, SALUTE_ARM_X);
            rightArm.yRot = Mth.lerp(salute, rightArm.yRot, SALUTE_ARM_Y);
            rightArm.zRot = Mth.lerp(salute, rightArm.zRot, SALUTE_ARM_Z);
            rightForearm.xRot = Mth.lerp(salute, rightForearm.xRot, SALUTE_FOREARM_X);
            rightForearm.zRot = Mth.lerp(salute, rightForearm.zRot, SALUTE_FOREARM_Z);
            head.xRot = Mth.lerp(salute, head.xRot, -0.05f);
            body.xRot = Mth.lerp(salute, body.xRot, -0.04f);
        }

        float shrug = golem.shrugAmount(partial);
        if (shrug > 0.0f) {
            // Out of bolts: a shake of the head and empty hands.
            head.yRot += Mth.sin(ageInTicks * 1.4f) * 0.45f * shrug;
            rightArm.zRot += 0.35f * shrug;
            leftArm.zRot -= 0.35f * shrug;
            rightForearm.xRot = Mth.lerp(shrug, rightForearm.xRot, -1.1f);
            leftForearm.xRot = Mth.lerp(shrug, leftForearm.xRot, -1.1f);
        }

        float slump = golem.slumpAmount(partial);
        if (slump > 0.0f) {
            blendTo(WardenPose.RUN_DOWN, slump);
        }
        WardenPose rising = golem.risingFrom();
        float rise = golem.riseAmount(partial);
        if (rising != null && rise > 0.0f) {
            blendTo(rising, rise);
        }
    }

    // ---------------- statues ----------------

    /** A statue: stock still in its pose, its key turned to {@code keyAngle}. */
    public void setupStatue(WardenPose pose, float keyAngle) {
        root.getAllParts().forEach(ModelPart::resetPose);
        statuePose(pose);
        keyBow.zRot = keyAngle;
        heart.zRot = -keyAngle * 0.75f;
    }

    /** Moves the joints {@code t} of the way from where the animation put them to a statue's pose. */
    private void blendTo(WardenPose pose, float t) {
        for (int i = 0; i < joints.length; i++) {
            ModelPart part = joints[i];
            saved[i * 4] = part.xRot;
            saved[i * 4 + 1] = part.yRot;
            saved[i * 4 + 2] = part.zRot;
            saved[i * 4 + 3] = part.y;
            part.resetPose();
        }
        statuePose(pose);
        for (int i = 0; i < joints.length; i++) {
            ModelPart part = joints[i];
            part.xRot = Mth.lerp(t, saved[i * 4], part.xRot);
            part.yRot = Mth.lerp(t, saved[i * 4 + 1], part.yRot);
            part.zRot = Mth.lerp(t, saved[i * 4 + 2], part.zRot);
            part.y = Mth.lerp(t, saved[i * 4 + 3], part.y);
        }
    }

    /** Sets a pose on joints at rest. */
    private void statuePose(WardenPose pose) {
        switch (pose) {
            case ATTENTION -> {
                // Heels together, arms pressed to its sides, chin up.
                head.xRot = -0.06f;
                rightArm.zRot = -0.04f;
                leftArm.zRot = 0.04f;
            }
            case SALUTE -> {
                rightArm.xRot = SALUTE_ARM_X;
                rightArm.yRot = SALUTE_ARM_Y;
                rightArm.zRot = SALUTE_ARM_Z;
                rightForearm.xRot = SALUTE_FOREARM_X;
                rightForearm.zRot = SALUTE_FOREARM_Z;
                leftArm.zRot = 0.04f;
                head.xRot = -0.05f;
                body.xRot = -0.04f;
            }
            case AT_EASE -> {
                // Feet apart, hands clasped at the small of its back.
                rightArm.xRot = 0.52f;
                rightArm.zRot = -0.61f;
                leftArm.xRot = 0.52f;
                leftArm.zRot = 0.61f;
                rightLeg.zRot = 0.09f;
                rightShin.zRot = -0.09f;
                leftLeg.zRot = -0.09f;
                leftShin.zRot = 0.09f;
                head.xRot = -0.03f;
            }
            case ON_GUARD -> {
                // Crouched behind an imagined crossbow, sighting down it.
                body.xRot = 0.1f;
                rightArm.xRot = -1.62f;
                rightArm.yRot = -0.22f;
                rightForearm.xRot = -0.05f;
                leftArm.xRot = -1.4f;
                leftArm.yRot = 0.38f;
                leftForearm.xRot = -0.3f;
                rightLeg.xRot = -0.22f;
                rightShin.xRot = 0.1f;
                leftLeg.xRot = 0.22f;
                float dip = LEG_LENGTH * (1.0f - Mth.cos(0.22f));
                body.y += dip;
                rightLeg.y += dip;
                leftLeg.y += dip;
                head.xRot = 0.08f;
            }
            case RUN_DOWN -> {
                // Slumped: head bowed, hat askew, knees gone, arms hanging.
                body.xRot = 0.25f;
                head.xRot = 0.6f;
                head.zRot = 0.12f;
                rightArm.xRot = -0.2f;
                rightArm.zRot = -0.05f;
                leftArm.xRot = -0.22f;
                leftArm.zRot = 0.07f;
                rightForearm.xRot = -0.1f;
                leftForearm.xRot = -0.12f;
                rightLeg.xRot = -0.3f;
                rightShin.xRot = 0.6f;
                leftLeg.xRot = -0.3f;
                leftShin.xRot = 0.6f;
                float sag = 0.45f;
                body.y += sag;
                rightLeg.y += sag;
                leftLeg.y += sag;
            }
        }
    }

}
