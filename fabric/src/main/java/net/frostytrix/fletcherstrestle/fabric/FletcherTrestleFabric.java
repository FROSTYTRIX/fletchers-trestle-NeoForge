package net.frostytrix.fletcherstrestle.fabric;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.ModSetup;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.frostytrix.fletcherstrestle.block.entity.ModBlockEntities;
import net.frostytrix.fletcherstrestle.fabric.storage.SlotsStorage;
import net.frostytrix.fletcherstrestle.fabric.storage.TankStorage;
import net.frostytrix.fletcherstrestle.command.ModCommands;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricNetwork;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricPlatform;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.trades.ModVillagerTradesEvent;
import net.frostytrix.fletcherstrestle.worldgen.PoolAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** The mod's entry point on Fabric. */
public class FletcherTrestleFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricPlatform.init();
        FabricNetwork.init();

        // Fabric registers at once, so this is the whole of registration.
        ModSetup.registerContent();
        NeoForgeConfigRegistry.INSTANCE.register(FletcherTrestle.MOD_ID, ModConfig.Type.SERVER, FletcherConfig.SERVER_SPEC);
        NeoForgeConfigRegistry.INSTANCE.register(FletcherTrestle.MOD_ID, ModConfig.Type.CLIENT, FletcherConfig.CLIENT_SPEC);

        ModSetup.entityAttributes((type, attributes) -> FabricDefaultAttributeRegistry.register(type, attributes));
        ModSetup.spawnPlacements(new ModSetup.SpawnPlacementSink() {
            @Override
            public <T extends Mob> void accept(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap,
                                               SpawnPlacements.SpawnPredicate<T> predicate) {
                SpawnPlacements.register(type, placement, heightmap, predicate);
            }
        });
        ModSetup.commonSetup();
        // Vanilla gives every spawn egg it knows at bootstrap one dispenser behaviour; ours come later.
        var dispenseEgg = DispenserBlock.DISPENSER_REGISTRY.get(Items.PIG_SPAWN_EGG);
        for (var egg : List.of(ModItems.EAGLE_SPAWN_EGG, ModItems.GARRISON_GOLEM_SPAWN_EGG, ModItems.DEER_SPAWN_EGG,
                ModItems.PHEASANT_SPAWN_EGG)) {
            DispenserBlock.registerBehavior(egg.get(), dispenseEgg);
        }

        FabricGameEvents.register();
        FabricLootModifiers.register();
        // Pipes, pumps and hoppers: the same access NeoForge gives through capabilities.
        FluidStorage.SIDED.registerForBlockEntity((vat, side) -> new TankStorage(vat.getFluidTank()), ModBlockEntities.DIPPING_VAT_BE.get());
        FluidStorage.SIDED.registerForBlockEntity((box, side) -> new TankStorage(box.getFluidTank()), ModBlockEntities.STEAM_BOX_BE.get());
        ItemStorage.SIDED.registerForBlockEntity((box, side) -> new SlotsStorage(box.getAutomationHandler()), ModBlockEntities.STEAM_BOX_BE.get());
        addBiomeSpawns();
        addTrades();
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
                ModCommands.onRegister(dispatcher, buildContext));
        ServerLifecycleEvents.SERVER_STARTING.register(PoolAdditions::onServerAboutToStart);
    }

    /** What NeoForge's biome modifiers (data/fletcherstrestle/neoforge/biome_modifier) add. */
    private static void addBiomeSpawns() {
        BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, FletcherTrestle.id("has_spawn/deer"))),
                ModEntities.DEER.get().getCategory(), ModEntities.DEER.get(), 10, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, FletcherTrestle.id("has_spawn/pheasant"))),
                ModEntities.PHEASANT.get().getCategory(), ModEntities.PHEASANT.get(), 10, 2, 4);
        BiomeModifications.addFeature(BiomeSelectors.tag(TagKey.create(Registries.BIOME, FletcherTrestle.id("has_eagle"))),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, FletcherTrestle.id("eagle_nest")));
    }

    /** NeoForge hands each profession's trades to an event as lists; here they're edited in place. */
    private static void addTrades() {
        for (Map.Entry<VillagerProfession, Int2ObjectMap<VillagerTrades.ItemListing[]>> entry : VillagerTrades.TRADES.entrySet()) {
            Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = new Int2ObjectOpenHashMap<>();
            for (int level = 1; level <= 5; level++) {
                VillagerTrades.ItemListing[] listings = entry.getValue().get(level);
                trades.put(level, listings == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(listings)));
            }
            ModVillagerTradesEvent.onVillagerTrades(entry.getKey(), trades);
            for (Int2ObjectMap.Entry<List<VillagerTrades.ItemListing>> level : trades.int2ObjectEntrySet()) {
                if (!level.getValue().isEmpty() || entry.getValue().containsKey(level.getIntKey())) {
                    entry.getValue().put(level.getIntKey(), level.getValue().toArray(VillagerTrades.ItemListing[]::new));
                }
            }
        }
    }
}
