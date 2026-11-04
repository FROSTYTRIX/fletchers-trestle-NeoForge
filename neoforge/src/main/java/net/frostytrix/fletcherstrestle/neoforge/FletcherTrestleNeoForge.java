package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.ModSetup;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.EagleEntity;
import net.frostytrix.fletcherstrestle.fluid.ModFluidTypes;
import net.frostytrix.fletcherstrestle.item.ModCreativeModeTabs;
import net.frostytrix.fletcherstrestle.loot.ModLootModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/** The mod's entry point on NeoForge. */
@Mod(FletcherTrestle.MOD_ID)
public class FletcherTrestleNeoForge {
    public FletcherTrestleNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.register(this);

        ModCreativeModeTabs.register(modEventBus);
        ModLootModifiers.register(modEventBus);
        ModFluidTypes.FLUID_TYPES.register(modEventBus);
        ModSetup.registerContent();

        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerEntityAttributes);
        modEventBus.addListener(this::onRegisterSpawnPlacements);

        modContainer.registerConfig(ModConfig.Type.SERVER, FletcherConfig.SERVER_SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, FletcherConfig.CLIENT_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModSetup::commonSetup);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        ModSetup.entityAttributes(event::put);
    }

    // Restrict where wild eagles spawn. The biome modifier narrows them to
    // the mountain-biome tag; this predicate adds altitude, sky-visibility,
    // and sky-light checks so they only appear on exposed ridges in daylight.
    //
    // The EAGLES_NATURAL_SPAWNING gate (on by default now that the eagle model
    // has shipped) lives inside checkEagleSpawnRules, NOT here: this event fires
    // during mod-loading registration, before the SERVER config is loaded, so
    // reading the config value here throws "Cannot get config value before
    // config is loaded." The placement is always registered; the predicate,
    // which runs at spawn-attempt time, once config is available: decides
    // whether any eagle actually spawns.
    private void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ModEntities.EAGLE.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                EagleEntity::checkEagleSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.DEER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.frostytrix.fletcherstrestle.entity.custom.DeerEntity::checkDeerSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                ModEntities.PHEASANT.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity::checkPheasantSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }


    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }
}
