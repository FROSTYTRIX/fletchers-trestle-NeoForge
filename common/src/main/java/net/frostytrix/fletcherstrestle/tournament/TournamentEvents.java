package net.frostytrix.fletcherstrestle.tournament;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;

/** Hands loosed and landing arrows to the Range Post running the archer's round. */
public final class TournamentEvents {
    private TournamentEvents() {
    }

    public static void onArrowLoosed(Entity entity, Level level, boolean loadedFromDisk) {
        if (level.isClientSide() || loadedFromDisk) return;
        if (entity instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer shooter) {
            RangePostBlockEntity.onArrowLoosed(arrow, shooter);
        }
    }

    public static void onArrowLanded(Projectile projectile, HitResult hit) {
        if (!projectile.level().isClientSide() && projectile instanceof AbstractArrow arrow) {
            RangePostBlockEntity.onArrowImpact(arrow, hit);
        }
    }
}
