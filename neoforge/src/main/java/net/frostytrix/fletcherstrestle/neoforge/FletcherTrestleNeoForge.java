package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.attachment.ModCrossbowAttachments;
import net.frostytrix.fletcherstrestle.progression.ModAttachments;
import net.frostytrix.fletcherstrestle.progression.ModCriteria;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.ModBlockEntities;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.effect.ModEffects;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.EagleEntity;
import net.frostytrix.fletcherstrestle.entity.custom.HeavyDummyEntity;
import net.frostytrix.fletcherstrestle.fluid.ModFluidTypes;
import net.frostytrix.fletcherstrestle.fluid.ModFluids;
import net.frostytrix.fletcherstrestle.item.ModCreativeModeTabs;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.loot.ModLootModifiers;
import net.frostytrix.fletcherstrestle.material.ModMaterialEffectTypes;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.menu.ModMenuTypes;
import net.frostytrix.fletcherstrestle.recipe.ModRecipes;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.frostytrix.fletcherstrestle.worldgen.ModFeatures;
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
        net.frostytrix.fletcherstrestle.item.ModArmorMaterials.register();
        ModItems.register();
        ModBlocks.register();
        ModDataComponents.register();
        ModMenuTypes.register();
        ModBlockEntities.register();
        ModEntities.register();
        net.frostytrix.fletcherstrestle.garrison.ModPoiTypes.register();
        ModEffects.register();
        ModLootModifiers.register(modEventBus);
        net.frostytrix.fletcherstrestle.loot.ModLootFunctions.register();
        ModFluidTypes.FLUID_TYPES.register(modEventBus);
        ModFluids.register();
        ModSounds.register();
        ModFeatures.register();
        net.frostytrix.fletcherstrestle.worldgen.ModStructureTypes.register();
        // MaterialEffectType registry + the six datapack-driven material registries
        // (data/<ns>/fletcherstrestle/{bow_limb,arrow_head,...}/<id>.json, synced to clients).
        ModMaterialEffectTypes.register();
        ModMaterialRegistries.register();
        // Data-driven crossbow attachments (crossbow_attachment/<id>.json, synced to clients).
        ModCrossbowAttachments.register();
        // Per-player archery XP data attachment.
        ModAttachments.register();
        // Data maps (mob armory, native woods, garland feathers) are made as their classes load.
        net.frostytrix.fletcherstrestle.armory.MobArmory.register();
        net.frostytrix.fletcherstrestle.armory.NativeWoods.register();
        net.frostytrix.fletcherstrestle.component.GarlandFeather.register();
        // Custom advancement triggers.
        ModCriteria.register();

        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerEntityAttributes);
        modEventBus.addListener(this::onRegisterSpawnPlacements);

        ModRecipes.register();
        modContainer.registerConfig(ModConfig.Type.SERVER, FletcherConfig.SERVER_SPEC);
        modContainer.registerConfig(ModConfig.Type.CLIENT, FletcherConfig.CLIENT_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Let dispensers fire modular arrows like any other arrow (carrying their assembly).
        event.enqueueWork(() -> net.minecraft.world.level.block.DispenserBlock.registerBehavior(
                ModItems.MODULAR_ARROW.get(),
                new net.minecraft.core.dispenser.ProjectileDispenseBehavior(ModItems.MODULAR_ARROW.get())));
        // A water cauldron washes the dye out of a quiver or a bow's grip wrap,
        // as it does for leather armour.
        event.enqueueWork(() -> {
            var washes = net.minecraft.core.cauldron.CauldronInteraction.WATER.map();
            for (var item : java.util.List.of(ModItems.LEATHER_QUIVER, ModItems.IRON_QUIVER,
                    ModItems.DIAMOND_QUIVER, ModItems.NETHERITE_QUIVER, ModItems.MODULAR_BOW,
                    ModItems.HUNTERS_HOOD, ModItems.HUNTERS_CLOAK)) {
                washes.put(item.get(), net.minecraft.core.cauldron.CauldronInteraction.DYED_ITEM);
            }
        });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.HEAVY_DUMMY.get(), HeavyDummyEntity.createAttributes().build());
        event.put(ModEntities.GARRISON_GOLEM.get(),
                net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity.createAttributes().build());
        event.put(ModEntities.DEER.get(),
                net.frostytrix.fletcherstrestle.entity.custom.DeerEntity.createAttributes().build());
        event.put(ModEntities.PHEASANT.get(),
                net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity.createAttributes().build());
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
