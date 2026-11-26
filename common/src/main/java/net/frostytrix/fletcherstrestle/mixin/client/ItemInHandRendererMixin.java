package net.frostytrix.fletcherstrestle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.fletcherstrestle.client.ShowcaseDirector;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla's {@code ItemInHandRenderer.renderArmWithItem}'s {@code case BOW}
 * computes a normalised draw progress as {@code f8 / 20.0F}, then feeds
 * that into a Z-axis scale ({@code 1 + f12 * 0.2}): the visible
 * "stretching" you see as the bow is drawn back.
 *
 * <p>The 20.0F divisor is hardcoded for the vanilla bow's 20-tick draw.
 * Our modular bow's draw time varies per limb material (10 for birch,
 * 35 for dark oak, …). Without intervention the stretch animation runs
 * on a 20-tick schedule while the texture-stage transitions and the
 * FOV zoom run on the per-limb schedule: visually disjoint.</p>
 *
 * <p>Fix: when the held stack is a {@link ModularBowItem}, replace the
 * 20.0F divisor with the limb-specific draw time. {@code 20.0F} is
 * unique to the BOW case in this method (the crossbow case uses
 * {@code CrossbowItem.getChargeDuration} which is already per-item;
 * the brush + spear cases use 10.0F), so no slice is needed.</p>
 *
 * <p>Other mods change this same divisor for their own bows (UnionLib does).
 * A {@code @ModifyConstant} claims the constant for itself, so two of them
 * can't both apply and whichever loses crashes the game on startup.
 * {@code @ModifyExpressionValue} chains with them instead, and
 * {@code require = 0} keeps the game running if another mod rewrites this
 * code: the draw stretch then just keeps vanilla's timing.</p>
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "CONSTANT", args = "floatValue=20.0F"), require = 0)
    private float fletcherstrestle$bowDrawDivisor(float original, @Local(argsOnly = true) ItemStack stack) {
        if (stack.getItem() instanceof ModularBowItem bow) {
            float drawTime = bow.getDrawTime(stack);
            // Sanity-floor at 1 tick so a misconfigured material can't
            // produce a divide-by-zero or negative scale.
            return drawTime < 1.0F ? 1.0F : drawTime;
        }
        return original;
    }

    /**
     * The crossbow case times its charging animation by vanilla's 1.25 s charge. A
     * modular crossbow loads in its own time (wood, tuning, magazine): the hand pulls
     * the string back over that instead.
     */
    @ModifyExpressionValue(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I"),
            require = 0)
    private int fletcherstrestle$crossbowChargeTime(int original, @Local(argsOnly = true) AbstractClientPlayer player,
                                                    @Local(argsOnly = true) ItemStack stack) {
        if (stack.getItem() instanceof ModularCrossbowItem crossbow) {
            return crossbow.requiredChargeTicks(stack, player);
        }
        return original;
    }

    /**
     * Moves the first-person hand for the showcase videos (development only, see
     * {@link ShowcaseDirector}): a vertical frame is so narrow that the hand would sit
     * outside it. Applied right after the method pushes its pose, so it moves the
     * whole arm and item, animations included, and is undone when the method pops it.
     * While a bow or crossbow is drawn it eases over to a second offset: vanilla pulls a
     * drawn bow to the middle of the screen, where it would hide what it's aimed at.
     */
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0), require = 0)
    private void fletcherstrestle$showcaseHand(AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand,
                                               float swingProgress, ItemStack stack, float equippedProgress, PoseStack poseStack,
                                               MultiBufferSource buffer, int combinedLight, CallbackInfo ci) {
        float in = ShowcaseDirector.handIn();
        float up = ShowcaseDirector.handUp();
        float back = ShowcaseDirector.handBack();
        float[] draw = ShowcaseDirector.handDraw();
        if (draw != null && player.isUsingItem() && player.getUsedItemHand() == hand) {
            float t = Math.min(1.0F, (player.getTicksUsingItem() + partialTicks) / ShowcaseDirector.HAND_DRAW_TICKS);
            in += (draw[0] - in) * t;
            up += (draw[1] - up) * t;
            back += (draw[2] - back) * t;
        }
        if (in == 0.0F && up == 0.0F && back == 0.0F) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        poseStack.translate(arm == HumanoidArm.RIGHT ? -in : in, up, -back);
    }
}
