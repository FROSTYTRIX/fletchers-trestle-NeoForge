package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.command.ModCommands;
import net.frostytrix.fletcherstrestle.event.GameEvents;
import net.frostytrix.fletcherstrestle.trades.ModVillagerTradesEvent;
import net.frostytrix.fletcherstrestle.worldgen.PoolAdditions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/** NeoForge's game events, handed to the mod's common {@link GameEvents}. */
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID)
public final class NeoForgeGameEvents {
    private NeoForgeGameEvents() {
    }

    @SubscribeEvent
    public static void entityJoin(EntityJoinLevelEvent event) {
        GameEvents.entityJoin(event.getEntity(), event.getLevel(), event.loadedFromDisk());
    }

    @SubscribeEvent
    public static void projectileImpact(ProjectileImpactEvent event) {
        GameEvents.projectileImpact(event.getProjectile(), event.getRayTraceResult());
    }

    @SubscribeEvent
    public static void incomingDamage(LivingIncomingDamageEvent event) {
        event.setAmount(GameEvents.incomingDamage(event.getEntity(), event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void damageTaken(LivingDamageEvent.Post event) {
        GameEvents.damageTaken(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        GameEvents.death(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        GameEvents.playerTick(event.getEntity());
    }

    @SubscribeEvent
    public static void entityTick(EntityTickEvent.Post event) {
        GameEvents.entityTick(event.getEntity());
    }

    @SubscribeEvent
    public static void levelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            GameEvents.levelTick(level);
        }
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        GameEvents.loggedIn(event.getEntity());
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        GameEvents.loggedOut(event.getEntity());
    }

    @SubscribeEvent
    public static void useBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = GameEvents.useBlock(event.getEntity(), event.getLevel(), event.getHand(),
                event.getPos(), event.getItemStack());
        if (result != null) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    @SubscribeEvent
    public static void visibility(LivingEvent.LivingVisibilityEvent event) {
        event.modifyVisibility(GameEvents.visibility(event.getEntity(), event.getLookingEntity()));
    }

    @SubscribeEvent
    public static void itemPickup(ItemEntityPickupEvent.Pre event) {
        TriState can = event.canPickup();
        Boolean forced = can == TriState.DEFAULT ? null : can == TriState.TRUE;
        if (GameEvents.itemPickup(event.getPlayer(), event.getItemEntity(), forced)) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void serverAboutToStart(ServerAboutToStartEvent event) {
        PoolAdditions.onServerAboutToStart(event.getServer());
    }

    @SubscribeEvent
    public static void villagerTrades(VillagerTradesEvent event) {
        ModVillagerTradesEvent.onVillagerTrades(event.getType(), event.getTrades());
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        ModCommands.onRegister(event.getDispatcher(), event.getBuildContext());
    }
}
