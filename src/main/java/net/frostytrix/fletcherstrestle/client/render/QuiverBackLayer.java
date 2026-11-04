package net.frostytrix.fletcherstrestle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.item.custom.CarriedQuiver;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Hangs the player's quiver across their back.
 *
 * <p>It draws the quiver's own item model, which already carries the selected
 * arrow (see {@code QuiverBakedModel}), so the back and the inventory icon
 * always match.</p>
 *
 * <p>Placement is all in the constants below, in body-model space, where one unit
 * is one block, +Y points DOWN the back and +Z points out of it.</p>
 */
public class QuiverBackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /** Centre of the quiver on the back: halfway down the 12-pixel torso, just off its surface. */
    private static final float OFFSET_X = 0.0f;
    private static final float OFFSET_Y = 0.35f;
    private static final float OFFSET_Z = 0.17f;
    /** The item models render a block wide; the torso is half a block. */
    private static final float SCALE = 0.62f;
    /** Extra tilt on top of the sprite's own diagonal, in degrees. */
    private static final float TILT = 0.0f;
    /** How far chest armour stands off the body (a pixel), and so how far out the gear moves to clear it. */
    private static final float ARMOUR_DEPTH = 0.07f;

    private final ItemRenderer itemRenderer;

    public QuiverBackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                           ItemRenderer itemRenderer) {
        super(parent);
        this.itemRenderer = itemRenderer;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!FletcherConfig.QUIVER_ON_BACK.get() || player.isInvisible()) return;
        // An elytra's wings fold over the same spot.
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;

        ItemStack quiver = findQuiver(player);
        if (quiver.isEmpty()) return;

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(OFFSET_X, OFFSET_Y, OFFSET_Z + armourDepth(player));
        // Entity models render flipped on X and Y, which is a half turn about Z;
        // turning back puts the sprite upright.
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f + TILT));
        // A half turn about the vertical shows the item's front to someone behind
        // the player: the layers stack the right way (the arrow's shaft shows in
        // the mouth, over the back) and the mouth sits over the right shoulder,
        // where a right-handed archer reaches.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        poseStack.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(player, quiver, ItemDisplayContext.FIXED, false, poseStack, buffer,
                player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        poseStack.popPose();
    }

    /** Extra depth that keeps gear on the back clear of a chestplate; nothing without one. */
    static float armourDepth(AbstractClientPlayer player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.0f : ARMOUR_DEPTH;
    }

    /**
     * A quiver worn in a Curios slot, else the first in the inventory that isn't in either
     * hand: one being held isn't also on the back. Worn quivers reach every client, so other
     * players' show too; their inventories don't.
     */
    private static ItemStack findQuiver(AbstractClientPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        for (CarriedQuiver carried : CarriedQuiver.all(player)) {
            if (carried.stack() != mainHand && carried.stack() != offHand) {
                return carried.stack();
            }
        }
        return ItemStack.EMPTY;
    }
}
