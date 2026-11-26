package net.frostytrix.fletcherstrestle.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ModularArrowRenderer extends ArrowRenderer<ModularArrowEntity> {

    /** How close (squared, in blocks) your own just-loosed arrow can be to your eye and still be skipped. */
    private static final double ON_THE_EYE_SQ = 3.0 * 3.0;
    /** The hook's rope: how thick it is and how many twists a block it shows. */
    private static final double ROPE_WIDTH = 0.05;
    private static final double ROPE_TWISTS_PER_BLOCK = 4.0;

    public ModularArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ModularArrowEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ArrowAssembly assembly = entity.getSyncedItemStack().get(ModDataComponents.ARROW_ASSEMBLY.get());
        if (assembly == null) return;
        if (onTheEye(entity, partialTicks)) return;

        // Prepare the rotation and shake (Vanilla Logic)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));

        float shake = (float) entity.shakeTime - partialTicks;
        if (shake > 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake * 3.0F) * shake));
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
        poseStack.scale(0.05625F, 0.05625F, 0.05625F);
        poseStack.translate(-4.0D, 0.0D, 0.0D);

        // Render the Layers
        // We render three times: Shaft -> Fletching -> Head
// Render the Layers
        renderPart(poseStack, buffer, packedLight, getTexture(assembly, "shaft"));

// Scale up microscopically so fletching renders just outside the shaft
        poseStack.scale(1.001F, 1.001F, 1.001F);
        renderPart(poseStack, buffer, packedLight, getTexture(assembly, "fletching"));

// Scale up again for the head
        poseStack.scale(1.001F, 1.001F, 1.001F);
        renderPart(poseStack, buffer, packedLight, getTexture(assembly, "head"));

// Glass-vial arrows get a tinted "liquid" overlay on top of the head, using
// the same head sprite layout. The texture should be a white silhouette of
// just the liquid inside the vial: colour is applied at render time so any
// potion can re-use the same texture. Arrows from the table store the head
// as "fletcherstrestle:glass_vial", those from commands as "glass_vial".
        if ("glass_vial".equals(net.frostytrix.fletcherstrestle.material.Materials.normaliseId(assembly.head()))) {
            PotionContents potion = entity.getSyncedItemStack().get(DataComponents.POTION_CONTENTS);
            if (potion != null) {
                int color = potion.getColor();
                int r = (color >> 16) & 0xFF;
                int g = (color >> 8) & 0xFF;
                int b = color & 0xFF;
                poseStack.scale(1.001F, 1.001F, 1.001F);
                ResourceLocation liquidTex = ResourceLocation.fromNamespaceAndPath(
                        FletcherTrestle.MOD_ID,
                        "textures/entity/projectiles/head/glass_vial_liquid.png");
                renderPartTinted(poseStack, buffer, packedLight, liquidTex, r, g, b, 255);
            }
        }

        poseStack.popPose();

        if (entity.isHooked()) {
            Entity owner = entity.getOwner();
            if (owner instanceof Player player) {
                renderGrapplingLine(entity, partialTicks, poseStack, buffer, player, packedLight);
            }
        }
    }

    /**
     * Your own arrow, in first person, in its first two ticks and still within 3 blocks of your eye. It leaves
     * from the eye, so for a few frames its fletching covered the middle of the screen. Vanilla skips a thrown
     * snowball the same way.
     */
    private boolean onTheEye(ModularArrowEntity entity, float partialTicks) {
        Camera camera = this.entityRenderDispatcher.camera;
        if (entity.tickCount >= 2 || camera.isDetached() || camera.getEntity() != entity.getOwner()) return false;
        return camera.getPosition().distanceToSqr(Mth.lerp(partialTicks, entity.xo, entity.getX()),
                Mth.lerp(partialTicks, entity.yo, entity.getY()), Mth.lerp(partialTicks, entity.zo, entity.getZ())) < ON_THE_EYE_SQ;
    }

    private void renderPart(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ResourceLocation texture) {
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityCutout(texture));
        // Drawing the 4 vanes/sides of the arrow
        for (int j = 0; j < 4; ++j) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            this.vertex(poseStack, vertexConsumer, -8, -2, 0, 0.0F, 0.0F, 0, 1, 0, packedLight);
            this.vertex(poseStack, vertexConsumer, 8, -2, 0, 0.5F, 0.0F, 0, 1, 0, packedLight);
            this.vertex(poseStack, vertexConsumer, 8, 2, 0, 0.5F, 0.15625F, 0, 1, 0, packedLight);
            this.vertex(poseStack, vertexConsumer, -8, 2, 0, 0.0F, 0.15625F, 0, 1, 0, packedLight);
        }
    }

    // Same geometry as renderPart but tints each vertex with the given RGBA.
    // Uses entityCutout (NOT translucent): the 4 vanes share the central axis,
    // and translucent blending makes them z-fight against each other at the
    // overlap. Cutout is binary (drawn or not), so it renders cleanly. Vanilla
    // TippedArrow uses the same render type for its tip overlay.
    private void renderPartTinted(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                  ResourceLocation texture, int r, int g, int b, int a) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutout(texture));
        for (int j = 0; j < 4; ++j) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            this.vertexColored(poseStack, vc, -8, -2, 0, 0.0F, 0.0F, 0, 1, 0, packedLight, r, g, b, a);
            this.vertexColored(poseStack, vc, 8, -2, 0, 0.5F, 0.0F, 0, 1, 0, packedLight, r, g, b, a);
            this.vertexColored(poseStack, vc, 8, 2, 0, 0.5F, 0.15625F, 0, 1, 0, packedLight, r, g, b, a);
            this.vertexColored(poseStack, vc, -8, 2, 0, 0.0F, 0.15625F, 0, 1, 0, packedLight, r, g, b, a);
        }
    }

    private void vertexColored(PoseStack poseStack, VertexConsumer consumer, int x, int y, int z,
                               float u, float v, int normalX, int normalZ, int normalY,
                               int packedLight, int r, int g, int b, int a) {
        consumer.addVertex(poseStack.last().pose(), (float) x, (float) y, (float) z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(poseStack.last(), (float) normalX, (float) normalY, (float) normalZ);
    }

    /**
     * Draws the hook's rope from the arrow (where the pose stack stands) to the middle of its owner. Two strips cross
     * along it, each turned square to the rope, so it reads the same from every side: a single strip with a fixed
     * offset showed edge on from some angles and vanished when the rope ran along that offset. The light goes from
     * the hook's to the player's, as a lead's does.
     */
    private void renderGrapplingLine(ModularArrowEntity arrow, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, Player player, int packedLight) {
        Vec3 rope = ropeEnd(player, partialTicks).subtract(arrow.getPosition(partialTicks));
        double length = rope.length();
        if (length < 1.0E-4) return;
        Vec3 along = rope.scale(1.0 / length);
        Vec3 across = along.cross(Math.abs(along.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0))
                .normalize().scale(ROPE_WIDTH / 2.0);
        Vec3 square = along.cross(across);
        int segments = Mth.clamp(Mth.ceil(length * ROPE_TWISTS_PER_BLOCK), 8, 128);
        int playerLight = this.entityRenderDispatcher.getPackedLightCoords(player, partialTicks);

        VertexConsumer consumer = buffer.getBuffer(RenderType.leash());
        Matrix4f matrix = poseStack.last().pose();
        // one triangle strip: out along the first strip, back along the second
        for (int i = 0; i <= segments; i++) {
            ropePair(consumer, matrix, rope, across, i, segments, packedLight, playerLight);
        }
        for (int i = segments; i >= 0; i--) {
            ropePair(consumer, matrix, rope, square, i, segments, packedLight, playerLight);
        }
    }

    /** Where the rope ties on: the middle of the player. */
    private static Vec3 ropeEnd(Player player, float partialTicks) {
        return player.getPosition(partialTicks).add(0.0, player.getBbHeight() * 0.5, 0.0);
    }

    private static void ropePair(VertexConsumer consumer, Matrix4f matrix, Vec3 rope, Vec3 half, int i, int segments,
                                 int hookLight, int playerLight) {
        float f = (float) i / segments;
        int light = LightTexture.pack(
                (int) Mth.lerp(f, LightTexture.block(hookLight), LightTexture.block(playerLight)),
                (int) Mth.lerp(f, LightTexture.sky(hookLight), LightTexture.sky(playerLight)));
        // every other twist a shade darker, like a lead
        float shade = i % 2 == 0 ? 1.0F : 0.82F;
        float x = (float) (rope.x * f);
        float y = (float) (rope.y * f);
        float z = (float) (rope.z * f);
        // the rope block's colours, lit on one edge
        consumer.addVertex(matrix, x - (float) half.x, y - (float) half.y, z - (float) half.z)
                .setColor((int) (156 * shade), (int) (112 * shade), (int) (49 * shade), 255).setLight(light);
        consumer.addVertex(matrix, x + (float) half.x, y + (float) half.y, z + (float) half.z)
                .setColor((int) (122 * shade), (int) (80 * shade), (int) (34 * shade), 255).setLight(light);
    }

    /** A hooked arrow out of view still draws its rope while any of the rope is in view. */
    @Override
    public boolean shouldRender(ModularArrowEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(entity, frustum, camX, camY, camZ)) return true;
        return entity.isHooked() && entity.getOwner() instanceof Player player
                && frustum.isVisible(new AABB(entity.position(), ropeEnd(player, 1.0F)).inflate(0.5));
    }

    private ResourceLocation getTexture(ArrowAssembly assembly, String part) {
        // Honors a def's texture override; otherwise builds the conventional
        // path in the material's own namespace. ".png" suffix because the
        // entity renderer expects a full texture path including extension.
        return switch (part) {
            case "shaft" -> net.frostytrix.fletcherstrestle.material.Materials.arrowShaftTexture(
                    assembly.shaft(), "textures/entity/projectiles/shaft", ".png");
            case "head" -> net.frostytrix.fletcherstrestle.material.Materials.arrowHeadTexture(
                    assembly.head(), "textures/entity/projectiles/head", ".png");
            default -> net.frostytrix.fletcherstrestle.material.Materials.arrowFletchingTexture(
                    assembly.fletching(), "textures/entity/projectiles/fletching", ".png");
        };
    }


    @Override
    public ResourceLocation getTextureLocation(ModularArrowEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
    }

    public void vertex(PoseStack poseStack, VertexConsumer consumer, int x, int y, int z, float u, float v, int normalX, int normalZ, int normalY, int packedLight) {
        consumer.addVertex(poseStack.last().pose(), (float) x, (float) y, (float) z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(poseStack.last(), (float) normalX, (float) normalY, (float) normalZ);
    }
}