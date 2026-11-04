package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.armory.ArmoryEvents;
import net.frostytrix.fletcherstrestle.command.ModCommands;
import net.frostytrix.fletcherstrestle.enchantment.ModEvents;
import net.frostytrix.fletcherstrestle.event.ArrowPhysicsEvents;
import net.frostytrix.fletcherstrestle.event.ArrowTraitEvents;
import net.frostytrix.fletcherstrestle.event.EagleGuardEvents;
import net.frostytrix.fletcherstrestle.event.ModServerEvents;
import net.frostytrix.fletcherstrestle.event.QuiverEvents;
import net.frostytrix.fletcherstrestle.event.SpyglassHuntHandler;
import net.frostytrix.fletcherstrestle.garrison.GarrisonEvents;
import net.frostytrix.fletcherstrestle.hunt.HuntEvents;
import net.frostytrix.fletcherstrestle.tournament.TournamentEvents;
import net.frostytrix.fletcherstrestle.trades.ModVillagerTradesEvent;
import net.frostytrix.fletcherstrestle.worldgen.PoolAdditions;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge's game events, handed to the mod's common handlers. Each handler gets its own
 * listener, so NeoForge runs them just as it did when they listened themselves.
 */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class NeoForgeGameEvents {
    private NeoForgeGameEvents() {
    }

    @SubscribeEvent
    public static void armoryOnMobJoin(EntityJoinLevelEvent event) {
        ArmoryEvents.onMobJoin(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void modOnArrowSpawn(EntityJoinLevelEvent event) {
        ModEvents.onArrowSpawn(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void modOnFollowThrough(ProjectileImpactEvent event) {
        ModEvents.onFollowThrough(event.getProjectile(), event.getRayTraceResult());
    }

    @SubscribeEvent
    public static void modOnArrowImpact(ProjectileImpactEvent event) {
        ModEvents.onArrowImpact(event.getProjectile(), event.getRayTraceResult());
    }

    @SubscribeEvent
    public static void modOnPlayerTick(PlayerTickEvent.Post event) {
        ModEvents.onPlayerTick(event.getEntity());
    }

    @SubscribeEvent
    public static void arrowPhysicsOnArrowSpawn(EntityJoinLevelEvent event) {
        ArrowPhysicsEvents.onArrowSpawn(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void arrowTraitOnArrowTick(EntityTickEvent.Post event) {
        ArrowTraitEvents.onArrowTick(event.getEntity());
    }

    @SubscribeEvent
    public static void arrowTraitOnArrowHit(LivingDamageEvent.Post event) {
        ArrowTraitEvents.onArrowHit(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void eagleGuardOnOwnerHurt(LivingDamageEvent.Post event) {
        EagleGuardEvents.onOwnerHurt(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void modServerOnRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        cancelWith(event, ModServerEvents.onRightClickBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getPos(), event.getItemStack()));
    }

    @SubscribeEvent
    public static void modServerOnPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ModServerEvents.onPlayerLoggedOut(event.getEntity());
    }

    @SubscribeEvent
    public static void modServerOnPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        ModServerEvents.onPlayerLoggedIn(event.getEntity());
    }

    @SubscribeEvent
    public static void modServerOnArrowDamage(LivingDamageEvent.Post event) {
        ModServerEvents.onArrowDamage(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void modServerOnArrowKill(LivingDeathEvent event) {
        ModServerEvents.onArrowKill(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void modServerOnCalledShot(LivingIncomingDamageEvent event) {
        event.setAmount(ModServerEvents.onCalledShot(event.getEntity(), event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void modServerOnPlayerTick(PlayerTickEvent.Post event) {
        ModServerEvents.onPlayerTick(event.getEntity());
    }

    @SubscribeEvent
    public static void modServerOnArrowHitTarget(ProjectileImpactEvent event) {
        ModServerEvents.onArrowHitTarget(event.getProjectile(), event.getRayTraceResult());
    }

    @SubscribeEvent
    public static void spyglassHuntHandlerOnPlayerTick(PlayerTickEvent.Post event) {
        SpyglassHuntHandler.onPlayerTick(event.getEntity());
    }

    @SubscribeEvent
    public static void spyglassHuntHandlerOnPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SpyglassHuntHandler.onPlayerLogout(event.getEntity());
    }

    @SubscribeEvent
    public static void garrisonOnUseTrigger(PlayerInteractEvent.RightClickBlock event) {
        cancelWith(event, GarrisonEvents.onUseTrigger(event.getEntity(), event.getLevel(), event.getHand(), event.getPos(), event.getItemStack()));
    }

    @SubscribeEvent
    public static void garrisonOnCaptainDeath(LivingDeathEvent event) {
        GarrisonEvents.onCaptainDeath(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void garrisonOnBoltJoin(EntityJoinLevelEvent event) {
        GarrisonEvents.onBoltJoin(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void huntOnVisibility(LivingEvent.LivingVisibilityEvent event) {
        event.modifyVisibility(HuntEvents.onVisibility(event.getEntity(), event.getLookingEntity()));
    }

    @SubscribeEvent
    public static void huntOnArrowLoosed(EntityJoinLevelEvent event) {
        HuntEvents.onArrowLoosed(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void huntOnAmbush(LivingIncomingDamageEvent event) {
        event.setAmount(HuntEvents.onAmbush(event.getEntity(), event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void huntOnWingShot(LivingDeathEvent event) {
        HuntEvents.onWingShot(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void huntOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HuntEvents.onLogout(event.getEntity());
    }

    @SubscribeEvent
    public static void tournamentOnArrowLoosed(EntityJoinLevelEvent event) {
        TournamentEvents.onArrowLoosed(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void tournamentOnArrowLanded(ProjectileImpactEvent event) {
        TournamentEvents.onArrowLanded(event.getProjectile(), event.getRayTraceResult());
    }

    @SubscribeEvent
    public static void poolAdditionsOnServerAboutToStart(ServerAboutToStartEvent event) {
        PoolAdditions.onServerAboutToStart(event.getServer());
    }

    @SubscribeEvent
    public static void modVillagerTradesOnVillagerTrades(VillagerTradesEvent event) {
        ModVillagerTradesEvent.onVillagerTrades(event.getType(), event.getTrades());
    }

    @SubscribeEvent
    public static void modCommandsOnRegister(RegisterCommandsEvent event) {
        ModCommands.onRegister(event.getDispatcher(), event.getBuildContext());
    }

    @SubscribeEvent
    public static void quiverItemPickup(ItemEntityPickupEvent.Pre event) {
        TriState can = event.canPickup();
        Boolean forced = can == TriState.DEFAULT ? null : can == TriState.TRUE;
        if (QuiverEvents.onItemPickup(event.getPlayer(), event.getItemEntity(), forced)) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    private static void cancelWith(PlayerInteractEvent.RightClickBlock event, @Nullable InteractionResult result) {
        if (result != null) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }
}
