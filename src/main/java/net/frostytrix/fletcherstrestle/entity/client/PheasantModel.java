package net.frostytrix.fletcherstrestle.entity.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity;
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
 * A pheasant: a plump body, a long barred tail, a small head on a short neck.
 *
 * <p>Animation: a bobbing walk, a tail that flicks, and in flight a whirr of
 * wingbeats on the climb that settles into a held glide, legs tucked up.</p>
 */
public class PheasantModel extends HierarchicalModel<PheasantEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "pheasant"), "main");

    /** Share of a wingbeat spent on the downstroke, as on the eagle. */
    private static final float DOWNSTROKE = 0.4f;
    /** How far each folded wing swings out at the shoulder to beat: about level. */
    private static final float WINGS_OPEN = 1.35f;
    /** Gliding, the wings are held a little above level, bowed down at the tips. */
    private static final float WINGS_GLIDE = 1.5f;
    /** Wingbeats per tick on the climb: the pheasant's whirr. */
    private static final float BEATS_PER_TICK = 0.35f;
    /** Ground speed, in blocks a tick, at which its steps are in full swing. */
    private static final float FULL_STEP = 0.04f;
    /** From hip to sole, in pixels. */
    private static final float LEG_LENGTH = 3.5f;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightPrimaries;
    private final ModelPart leftPrimaries;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;

    public PheasantModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.tail = body.getChild("tail");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightPrimaries = rightWing.getChild("right_primaries");
        this.leftPrimaries = leftWing.getChild("left_primaries");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftFoot = leftLeg.getChild("left_foot");
    }

    public static LayerDefinition createBodyLayer() {
        // model parts: begin
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-2.5F, -2.5F, -3.5F, 5.0F, 5.0F, 7.0F)
                .texOffs(0, 21).addBox(-2.0F, -1.4F, -4.5F, 4.0F, 4.0F, 3.0F)
                .texOffs(44, 12).addBox(-2.0F, -2.8F, 2.0F, 4.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 18.5F, 0.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(26, 21).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -3.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(14, 21).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(8, 28).addBox(-0.5F, -0.9F, -3.6F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.23F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 0.0F, 12.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, 4.5F, 0.42F, 0.0F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create(),
                PartPose.offset(-2.8F, -2.2F, -2.5F));
        PartDefinition rightCovert = rightWing.addOrReplaceChild("right_covert", CubeListBuilder.create()
                .texOffs(12, 12).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition rightPrimaries = rightWing.addOrReplaceChild("right_primaries", CubeListBuilder.create()
                .texOffs(34, 12).addBox(0.0F, 0.0F, 0.0F, 0.0F, 3.0F, 5.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 4.0F, 0.0F, 0.28F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create(),
                PartPose.offset(2.8F, -2.2F, -2.5F));
        PartDefinition leftCovert = leftWing.addOrReplaceChild("left_covert", CubeListBuilder.create()
                .texOffs(0, 12).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition leftPrimaries = leftWing.addOrReplaceChild("left_primaries", CubeListBuilder.create()
                .texOffs(24, 12).addBox(0.0F, 0.0F, 0.0F, 0.0F, 3.0F, 5.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 4.0F, 0.0F, -0.28F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(4, 28).addBox(-0.5F, 0.4F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.1F)),
                PartPose.offset(-1.6F, 20.5F, 0.5F));
        PartDefinition rightFoot = rightLeg.addOrReplaceChild("right_foot", CubeListBuilder.create()
                .texOffs(48, 21).addBox(-1.5F, 0.0F, -2.5F, 3.0F, 0.0F, 4.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offset(0.0F, 3.45F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-0.5F, 0.4F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.1F, -0.1F)),
                PartPose.offset(1.6F, 20.5F, 0.5F));
        PartDefinition leftFoot = leftLeg.addOrReplaceChild("left_foot", CubeListBuilder.create()
                .texOffs(34, 21).addBox(-1.5F, 0.0F, -2.5F, 3.0F, 0.0F, 4.0F, new CubeDeformation(0.01F, 0.01F, 0.01F)),
                PartPose.offset(0.0F, 3.45F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
        // model parts: end
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PheasantEntity pheasant, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - pheasant.tickCount;

        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.7f;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7f;

        // On foot: quick short steps in time with the ground covered, the body
        // rocking a little from foot to foot, and the head thrust forward with
        // each step and held while the body catches up, as game birds walk.
        // All of it fades out as the bird takes to the air.
        float flight = pheasant.flight(partial);
        float ground = 1.0f - flight;
        float stride = pheasant.stride(partial);
        float step = Math.min(1.0f, pheasant.pace(partial) / FULL_STEP) * ground;
        float phase = Mth.TWO_PI * stride;
        rightLeg.xRot = Mth.cos(phase) * 0.7f * step;
        leftLeg.xRot = Mth.cos(phase + Mth.PI) * 0.7f * step;
        body.zRot += Mth.sin(phase) * 0.06f * step;
        // A leg swung out reaches less far down: lower the bird to keep both feet on the ground.
        root.y += Math.abs(Mth.cos(phase)) * LEG_LENGTH * (1.0f - Mth.cos(0.7f)) * step;
        float bob = fraction(stride * 2.0f);
        float thrust = bob < 0.3f ? Mth.sin(bob / 0.3f * Mth.HALF_PI) : 1.0f - (bob - 0.3f) / 0.7f;
        neck.xRot += (thrust - 0.5f) * 0.3f * step;
        head.xRot -= (thrust - 0.5f) * 0.3f * step;

        // The tail flicks up now and then.
        float flick = (ageInTicks + pheasant.getId() * 11) % 70.0f;
        if (flick < 8.0f) {
            tail.xRot += Mth.sin(flick / 8.0f * Mth.PI) * 0.35f * ground;
        }

        if (flight <= 0.0f) {
            return;
        }
        // In the air: fast, deep beats on the climb, easing into the glide over
        // the last few ticks of it, then the wings held out with only a tremor.
        // The flight pose blends in fast on the flush and out over a few ticks on landing.
        float climbing = pheasant.isFlying()
                ? Mth.clamp((PheasantEntity.CLIMB_TICKS - pheasant.ticksFlying(partial)) / 4.0f, 0.0f, 1.0f) : 0.0f;
        float t = fraction(ageInTicks * BEATS_PER_TICK);
        float stroke = stroke(t);
        float open = Mth.lerp(climbing, WINGS_GLIDE, WINGS_OPEN);
        float amplitude = 0.05f + climbing * 0.75f;
        // The wings are modelled folded; the shoulder swings them out and the
        // beat rocks them about that, as on the eagle. Stroke +1 is wings down.
        leftWing.zRot = flight * (-open + amplitude * stroke);
        rightWing.zRot = flight * (open - amplitude * stroke);
        // The flight feathers straighten out from their fold and lag the beat.
        leftPrimaries.yRot = Mth.lerp(flight, leftPrimaries.yRot, 0.0f);
        rightPrimaries.yRot = Mth.lerp(flight, rightPrimaries.yRot, 0.0f);
        float lag = stroke(fraction(t - 0.1f)) - stroke;
        leftPrimaries.zRot = flight * amplitude * 0.6f * lag;
        rightPrimaries.zRot = -flight * amplitude * 0.6f * lag;
        // Legs drawn up flat under the tail, toes folded back along them; neck
        // stretched out ahead, head level.
        rightLeg.xRot = Mth.lerp(flight, rightLeg.xRot, 1.5f);
        leftLeg.xRot = Mth.lerp(flight, leftLeg.xRot, 1.5f);
        rightFoot.xRot = 1.5f * flight;
        leftFoot.xRot = 1.5f * flight;
        body.xRot = Mth.lerp(flight, body.xRot, -0.25f * climbing + 0.05f);
        neck.xRot += 0.9f * flight;
        head.xRot -= 0.75f * flight;
        tail.xRot = Mth.lerp(flight, tail.xRot, 0.15f);
    }

    /** Wing position through a beat, from -1 (up) to +1 (down): a quick downstroke, a slower recovery. */
    private static float stroke(float t) {
        if (t < DOWNSTROKE) {
            return -Mth.cos(Mth.PI * t / DOWNSTROKE);
        }
        return Mth.cos(Mth.PI * (t - DOWNSTROKE) / (1.0f - DOWNSTROKE));
    }

    private static float fraction(float x) {
        return x - Mth.floor(x);
    }
}
