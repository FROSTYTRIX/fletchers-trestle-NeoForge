package net.frostytrix.fletcherstrestle.entity;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.BlackHoleEntity;
import net.frostytrix.fletcherstrestle.entity.custom.EagleEntity;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.entity.custom.HeavyDummyEntity;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, FletcherTrestle.MOD_ID);

    public static final Supplier<EntityType<ModularArrowEntity>> MODULAR_ARROW =
            ENTITY_TYPES.register("modular_arrow", () ->
                    EntityType.Builder.<ModularArrowEntity>of(ModularArrowEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(1)
                            .build("modular_arrow")
            );

    public static final Supplier<EntityType<HeavyDummyEntity>> HEAVY_DUMMY =
            ENTITY_TYPES.register("heavy_dummy", () ->
                    EntityType.Builder.of(HeavyDummyEntity::new, MobCategory.MISC)
                            .sized(0.6f, 1.8f)
                            .build("heavy_dummy")
            );

    public static final Supplier<EntityType<EagleEntity>> EAGLE =
            ENTITY_TYPES.register("eagle", () ->
                    EntityType.Builder.of(EagleEntity::new, MobCategory.CREATURE)
                            .sized(0.6F, 0.9F)          // roughly hawk-sized
                            .clientTrackingRange(8)      // players see it at 128 blocks
                            .updateInterval(1)           // fast sync: it flies
                            .build("eagle")
            );

    public static final Supplier<EntityType<BlackHoleEntity>> BLACK_HOLE =
            ENTITY_TYPES.register("black_hole", () ->
                    EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                            .sized(3.0F, 3.0F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("black_hole")
            );

    public static final Supplier<EntityType<GarrisonGolemEntity>> GARRISON_GOLEM =
            ENTITY_TYPES.register("garrison_golem", () ->
                    EntityType.Builder.of(GarrisonGolemEntity::new, MobCategory.MISC)
                            .sized(0.7F, 1.9F)
                            .clientTrackingRange(10)
                            .build("garrison_golem")
            );

    public static final Supplier<EntityType<net.frostytrix.fletcherstrestle.entity.custom.DeerEntity>> DEER =
            ENTITY_TYPES.register("deer", () ->
                    EntityType.Builder.of(net.frostytrix.fletcherstrestle.entity.custom.DeerEntity::new, MobCategory.CREATURE)
                            .sized(0.9F, 1.6F)
                            .clientTrackingRange(10)
                            .build("deer")
            );

    public static final Supplier<EntityType<net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity>> PHEASANT =
            ENTITY_TYPES.register("pheasant", () ->
                    EntityType.Builder.of(net.frostytrix.fletcherstrestle.entity.custom.PheasantEntity::new, MobCategory.CREATURE)
                            .sized(0.5F, 0.6F)
                            .clientTrackingRange(10)
                            .build("pheasant")
            );

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}