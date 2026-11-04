package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.ModSetup;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.fluid.ModFluidTypes;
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

    private void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        ModSetup.spawnPlacements(new ModSetup.SpawnPlacementSink() {
            @Override
            public <T extends net.minecraft.world.entity.Mob> void accept(net.minecraft.world.entity.EntityType<T> type,
                    net.minecraft.world.entity.SpawnPlacementType placement,
                    net.minecraft.world.level.levelgen.Heightmap.Types heightmap,
                    net.minecraft.world.entity.SpawnPlacements.SpawnPredicate<T> predicate) {
                event.register(type, placement, heightmap, predicate, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }


    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }
}
