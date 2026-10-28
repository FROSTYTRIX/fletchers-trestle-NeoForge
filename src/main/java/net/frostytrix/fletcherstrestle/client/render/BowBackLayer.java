package net.frostytrix.fletcherstrestle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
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
 * Slings a modular bow the player isn't holding across their back, under the
 * quiver and along the other diagonal. It draws the bow's own item model, so it
 * shows its real limbs, riser, string and grip wrap, as on the Weapon Rack.
 *
 * <p>Placement is all in the constants below, in body-model space, where one unit
 * is one block, +Y points DOWN the back and +Z points out of it.</p>
 */
public class BowBackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    /**
     * Centre of the bow on the back. It sits up and over towards the left
     * shoulder (+X), off the quiver's centre, so the grip clears the quiver
     * instead of hiding under it.
     */
    private static final float OFFSET_X = 0.10f;
    private static final float OFFSET_Y = 0.30f;
    /** Just under the quiver (QuiverBackLayer sits at 0.17), so the quiver hangs over it. */
    private static final float OFFSET_Z = 0.15f;
    private static final float SCALE = 0.85f;
    /** Turns the sprite's diagonal across the quiver's, in degrees about the back's normal. */
    private static final float TILT = 90.0f;

    private final ItemRenderer itemRenderer;

    public BowBackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                        ItemRenderer itemRenderer) {
        super(parent);
        this.itemRenderer = itemRenderer;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!FletcherConfig.BOW_ON_BACK.get() || player.isInvisible()) return;
        // An elytra's wings fold over the same spot.
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;

        ItemStack bow = findBow(player);
        if (bow.isEmpty()) return;

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(OFFSET_X, OFFSET_Y, OFFSET_Z + QuiverBackLayer.armourDepth(player));
        // Entity models render flipped on X and Y, a half turn about Z.
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f + TILT));
        // Faces front to someone behind, as the quiver does, so the two still cross.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        poseStack.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(player, bow, ItemDisplayContext.FIXED, false, poseStack, buffer,
                player.level(), light, OverlayTexture.NO_OVERLAY, player.getId());
        poseStack.popPose();
    }

    /** The first modular bow in the inventory that isn't in either hand. */
    private static ItemStack findBow(AbstractClientPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof ModularBowItem && stack != mainHand && stack != offHand) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
