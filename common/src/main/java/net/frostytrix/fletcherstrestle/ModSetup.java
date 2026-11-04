package net.frostytrix.fletcherstrestle;

import net.frostytrix.fletcherstrestle.armory.MobArmory;
import net.frostytrix.fletcherstrestle.armory.NativeWoods;
import net.frostytrix.fletcherstrestle.attachment.ModCrossbowAttachments;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.ModBlockEntities;
import net.frostytrix.fletcherstrestle.component.GarlandFeather;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.effect.ModEffects;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.custom.DeerEntity;
import net.frostytrix.fletcherstrestle.entity.custom.EagleEntity;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.entity.custom.HeavyDummyEntity;
import net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity;
import net.frostytrix.fletcherstrestle.fluid.ModFluids;
import net.frostytrix.fletcherstrestle.garrison.ModPoiTypes;
import net.frostytrix.fletcherstrestle.item.ModArmorMaterials;
import net.frostytrix.fletcherstrestle.item.ModCreativeModeTabs;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.loot.ModLootFunctions;
import net.frostytrix.fletcherstrestle.material.ModMaterialEffectTypes;
import net.frostytrix.fletcherstrestle.material.ModMaterialRegistries;
import net.frostytrix.fletcherstrestle.menu.ModMenuTypes;
import net.frostytrix.fletcherstrestle.progression.ModAttachments;
import net.frostytrix.fletcherstrestle.progression.ModCriteria;
import net.frostytrix.fletcherstrestle.recipe.ModRecipes;
import net.frostytrix.fletcherstrestle.sound.ModSounds;
import net.frostytrix.fletcherstrestle.worldgen.ModFeatures;
import net.frostytrix.fletcherstrestle.worldgen.ModStructureTypes;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.dispenser.ProjectileDispenseBehavior;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.block.DispenserBlock;

import java.util.List;
import java.util.function.BiConsumer;

/** Setting the mod up, the same on both loaders. Each loader's entry point calls these. */
public final class ModSetup {
    private ModSetup() {
    }

    /** Loads every registry class, which registers its entries. Call once, as the mod loads. */
    public static void registerContent() {
        ModArmorMaterials.register();
        ModItems.register();
        ModBlocks.register();
        ModDataComponents.register();
        ModMenuTypes.register();
        ModBlockEntities.register();
        ModEntities.register();
        ModPoiTypes.register();
        ModEffects.register();
        ModLootFunctions.register();
        ModFluids.register();
        ModSounds.register();
        ModFeatures.register();
        ModStructureTypes.register();
        // MaterialEffectType registry + the six datapack-driven material registries
        // (data/<ns>/fletcherstrestle/{bow_limb,arrow_head,...}/<id>.json, synced to clients).
        ModMaterialEffectTypes.register();
        ModMaterialRegistries.register();
        // Data-driven crossbow attachments (crossbow_attachment/<id>.json, synced to clients).
        ModCrossbowAttachments.register();
        // Per-player archery XP data attachment.
        ModAttachments.register();
        // Data maps (mob armory, native woods, garland feathers) are made as their classes load.
        MobArmory.register();
        NativeWoods.register();
        GarlandFeather.register();
        // Custom advancement triggers.
        ModCriteria.register();
        ModRecipes.register();
        ModCreativeModeTabs.register();
    }

    /** The attributes each of the mod's living entities is made with. */
    public static void entityAttributes(BiConsumer<EntityType<? extends LivingEntity>, AttributeSupplier> sink) {
        sink.accept(ModEntities.EAGLE.get(), EagleEntity.createAttributes().build());
        sink.accept(ModEntities.HEAVY_DUMMY.get(), HeavyDummyEntity.createAttributes().build());
        sink.accept(ModEntities.GARRISON_GOLEM.get(), GarrisonGolemEntity.createAttributes().build());
        sink.accept(ModEntities.DEER.get(), DeerEntity.createAttributes().build());
        sink.accept(ModEntities.PHEASANT.get(), PheasantEntity.createAttributes().build());
    }

    /**
     * Where each of the mod's mobs may spawn. Wild eagles keep to high, open ground in daylight; the
     * {@code eagles.natural_spawning} gate is read inside the predicate, at spawn time, because the
     * server config isn't loaded yet when placements are registered.
     */
    public static void spawnPlacements(SpawnPlacementSink sink) {
        sink.accept(ModEntities.EAGLE.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EagleEntity::checkEagleSpawnRules);
        sink.accept(ModEntities.DEER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeerEntity::checkDeerSpawnRules);
        sink.accept(ModEntities.PHEASANT.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PheasantEntity::checkPheasantSpawnRules);
    }

    @FunctionalInterface
    public interface SpawnPlacementSink {
        <T extends Mob> void accept(EntityType<T> type, SpawnPlacementType placement, Heightmap.Types heightmap,
                                    SpawnPlacements.SpawnPredicate<T> predicate);
    }

    /** Once everything is registered, on the main thread. */
    public static void commonSetup() {
        // Let dispensers fire modular arrows like any other arrow (carrying their assembly).
        DispenserBlock.registerBehavior(ModItems.MODULAR_ARROW.get(),
                new ProjectileDispenseBehavior(ModItems.MODULAR_ARROW.get()));
        // A water cauldron washes the dye out of a quiver or a bow's grip wrap,
        // as it does for leather armour.
        var washes = CauldronInteraction.WATER.map();
        for (var item : List.of(ModItems.LEATHER_QUIVER, ModItems.IRON_QUIVER,
                ModItems.DIAMOND_QUIVER, ModItems.NETHERITE_QUIVER, ModItems.MODULAR_BOW,
                ModItems.HUNTERS_HOOD, ModItems.HUNTERS_CLOAK)) {
            washes.put(item.get(), CauldronInteraction.DYED_ITEM);
        }
    }
}
