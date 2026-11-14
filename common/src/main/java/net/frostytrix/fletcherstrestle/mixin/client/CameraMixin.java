package net.frostytrix.fletcherstrestle.mixin.client;

import net.frostytrix.fletcherstrestle.client.ClientState;
import net.frostytrix.fletcherstrestle.client.ShowcaseCamera;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Entity entity;

    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Unique
    private double fletcherstrestle$lastY;

    @Unique
    private long fletcherstrestle$lastRenderTime = 0;

    @ModifyVariable(method = "setPosition(DDD)V", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private double smoothCameraY(double y) {

        // Delta time since last frame, in seconds.
        long currentTime = Util.getMillis();
        if (this.fletcherstrestle$lastRenderTime == 0) {
            this.fletcherstrestle$lastRenderTime = currentTime;
        }
        double deltaTime = (currentTime - this.fletcherstrestle$lastRenderTime) / 1000.0;
        this.fletcherstrestle$lastRenderTime = currentTime;

        if (this.entity != null && this.entity.getVehicle() instanceof AbstractHorse && ClientState.isFreeLooking) {
            // Framerate-independent exponential decay (higher = tighter to the horse).
            double decay = 12.0;
            double smoothedY = y + (this.fletcherstrestle$lastY - y) * Math.exp(-decay * deltaTime);

            this.fletcherstrestle$lastY = smoothedY;
            return smoothedY;

        } else {
            this.fletcherstrestle$lastY = y;
            return y;
        }
    }

    // The showcase videos' camera moves (development only: they do nothing unless the showcase director runs).
    @Inject(method = "setup", at = @At("HEAD"), require = 0)
    private void fletcherstrestle$showcaseActor(BlockGetter level, Entity viewer, boolean thirdPerson, boolean mirrored,
                                                float partialTick, CallbackInfo ci) {
        ShowcaseCamera.beforeSetup(viewer, partialTick);
    }

    @Inject(method = "setup", at = @At("RETURN"), require = 0)
    private void fletcherstrestle$showcaseCamera(BlockGetter level, Entity viewer, boolean thirdPerson, boolean mirrored,
                                                 float partialTick, CallbackInfo ci) {
        ShowcaseCamera.Pose pose = ShowcaseCamera.afterSetup(partialTick);
        if (pose == null) return;
        this.setRotation(pose.yaw(), pose.pitch());
        this.setPosition(pose.x(), pose.y(), pose.z());
        // draws the player's body when the camera films them from somewhere else
        this.detached = ShowcaseCamera.showsPlayer();
    }
}
