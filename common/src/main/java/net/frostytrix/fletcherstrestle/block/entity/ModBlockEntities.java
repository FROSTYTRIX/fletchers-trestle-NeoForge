package net.frostytrix.fletcherstrestle.block.entity;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {

    public static final Registrar<BlockEntityType<?>> BLOCK_ENTITIES =
            Registrar.create(Registries.BLOCK_ENTITY_TYPE);

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<SteamBoxBlockEntity>> STEAM_BOX_BE =
            BLOCK_ENTITIES.register("steam_box_be", () ->
                    BlockEntityType.Builder.of(SteamBoxBlockEntity::new, ModBlocks.STEAM_BOX.get())
                            .build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<ShavingHorseBlockEntity>> SHAVING_HORSE_BE =
            BLOCK_ENTITIES.register("shaving_horse_be", () ->
                    BlockEntityType.Builder.of(ShavingHorseBlockEntity::new, ModBlocks.SHAVING_HORSE.get())
                            .build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<ArcheryTargetBlockEntity>> ARCHERY_TARGET_BE =
            BLOCK_ENTITIES.register("archery_target_be", () ->
                    BlockEntityType.Builder.of(ArcheryTargetBlockEntity::new, ModBlocks.ARCHERY_TARGET.get())
                            .build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<DippingVatBlockEntity>> DIPPING_VAT_BE =
            BLOCK_ENTITIES.register("dipping_vat_be", () ->
                    BlockEntityType.Builder.of(DippingVatBlockEntity::new, ModBlocks.DIPPING_VAT.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<EaglePerchBlockEntity>> EAGLE_PERCH_BE =
            BLOCK_ENTITIES.register("eagle_perch_be", () ->
                    BlockEntityType.Builder.of(EaglePerchBlockEntity::new, ModBlocks.EAGLE_PERCH.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<EagleNestBlockEntity>> EAGLE_NEST_BE =
            BLOCK_ENTITIES.register("eagle_nest_be", () ->
                    BlockEntityType.Builder.of(EagleNestBlockEntity::new, ModBlocks.EAGLE_NEST.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<CrossbowBenchBlockEntity>> CROSSBOW_BENCH_BE =
            BLOCK_ENTITIES.register("crossbow_bench_be", () ->
                    BlockEntityType.Builder.of(CrossbowBenchBlockEntity::new, ModBlocks.CROSSBOW_BENCH.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<ArrowSlitBlockEntity>> ARROW_SLIT_BE =
            BLOCK_ENTITIES.register("arrow_slit_be", () ->
                    BlockEntityType.Builder.of(ArrowSlitBlockEntity::new, ModBlocks.ARROW_SLIT.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<WeaponRackBlockEntity>> WEAPON_RACK_BE =
            BLOCK_ENTITIES.register("weapon_rack_be", () ->
                    BlockEntityType.Builder.of(WeaponRackBlockEntity::new, ModBlocks.WEAPON_RACK.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<RangePostBlockEntity>> RANGE_POST_BE =
            BLOCK_ENTITIES.register("range_post_be", () ->
                    BlockEntityType.Builder.of(RangePostBlockEntity::new, ModBlocks.RANGE_POST.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<AntlerBlockEntity>> ANTLER_BE =
            BLOCK_ENTITIES.register("antler_be", () ->
                    BlockEntityType.Builder.of(AntlerBlockEntity::new, ModBlocks.ANTLER.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<NailBlockEntity>> NAIL_BE =
            BLOCK_ENTITIES.register("nail_be", () ->
                    BlockEntityType.Builder.of(NailBlockEntity::new, ModBlocks.NAIL.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<EmplacementBlockEntity>> EMPLACEMENT_BE =
            BLOCK_ENTITIES.register("emplacement_be", () ->
                    BlockEntityType.Builder.of(EmplacementBlockEntity::new, ModBlocks.EMPLACEMENT.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<?>, BlockEntityType<WardenStatueBlockEntity>> WARDEN_STATUE_BE =
            BLOCK_ENTITIES.register("warden_statue_be", () ->
                    BlockEntityType.Builder.of(WardenStatueBlockEntity::new, ModBlocks.WARDEN_STATUE.get()).build(null)
            );

    public static void register() {
    }
}
