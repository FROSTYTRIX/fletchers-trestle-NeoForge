package net.frostytrix.fletcherstrestle.tournament;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** Hands loosed and landing arrows to the Range Post running the archer's round. */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class TournamentEvents {
    private TournamentEvents() {
    }

    @SubscribeEvent
    public static void onArrowLoosed(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (event.getEntity() instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer shooter) {
            RangePostBlockEntity.onArrowLoosed(arrow, shooter);
        }
    }

    @SubscribeEvent
    public static void onArrowLanded(ProjectileImpactEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof AbstractArrow arrow) {
            RangePostBlockEntity.onArrowImpact(arrow, event.getRayTraceResult());
        }
    }
}
