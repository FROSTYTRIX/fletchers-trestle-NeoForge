package net.frostytrix.fletcherstrestle.fabric.mixin;

import net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

/**
 * When an update changes an arrow slit's disguise on the client, re-light and redraw it: what
 * NeoForge does from the block entity's onDataPacket (see ArrowSlitModelDataMixin there).
 */
@Mixin(ArrowSlitBlockEntity.class)
public abstract class ArrowSlitSyncMixin {
    @Unique
    private BlockState fletcherstrestle$previousMimic;

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void fletcherstrestle$rememberMimic(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        fletcherstrestle$previousMimic = ((ArrowSlitBlockEntity) (Object) this).getMimic();
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void fletcherstrestle$mimicSynced(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        ArrowSlitBlockEntity slit = (ArrowSlitBlockEntity) (Object) this;
        if (slit.getLevel() != null && slit.getLevel().isClientSide()
                && !Objects.equals(fletcherstrestle$previousMimic, slit.getMimic())) {
            slit.onMimicSynced();
        }
    }
}
