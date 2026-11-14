package net.frostytrix.fletcherstrestle.component;

import net.frostytrix.fletcherstrestle.registry.Registrar;
import net.frostytrix.fletcherstrestle.registry.RegistryEntry;
import com.mojang.serialization.Codec;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;
import java.util.function.Supplier;

public class ModDataComponents {
    public static final Registrar<DataComponentType<?>> DATA_COMPONENT_TYPES =
            Registrar.create(Registries.DATA_COMPONENT_TYPE);

    public static final Supplier<DataComponentType<BowAssembly>> BOW_ASSEMBLY =
            DATA_COMPONENT_TYPES.register("bow_assembly", () ->
                    DataComponentType.<BowAssembly>builder()
                            .persistent(BowAssembly.CODEC)
                            .networkSynchronized(BowAssembly.STREAM_CODEC)
                            .build()
            );

    public static final Supplier<DataComponentType<ArrowAssembly>> ARROW_ASSEMBLY =
            DATA_COMPONENT_TYPES.register("arrow_assembly", () ->
                    DataComponentType.<ArrowAssembly>builder()
                            .persistent(ArrowAssembly.CODEC)
                            .networkSynchronized(ArrowAssembly.STREAM_CODEC)
                            .build()
            );

    public static final Supplier<DataComponentType<GarlandColours>> GARLAND_COLOURS =
            DATA_COMPONENT_TYPES.register("garland_colours", () ->
                    DataComponentType.<GarlandColours>builder()
                            .persistent(GarlandColours.CODEC)
                            .networkSynchronized(GarlandColours.STREAM_CODEC)
                            .build()
            );

    /** The nail a garland has been anchored to, waiting for its second end. */
    public static final Supplier<DataComponentType<net.minecraft.core.GlobalPos>> GARLAND_ANCHOR =
            DATA_COMPONENT_TYPES.register("garland_anchor", () ->
                    DataComponentType.<net.minecraft.core.GlobalPos>builder()
                            .persistent(net.minecraft.core.GlobalPos.CODEC)
                            .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC)
                            .build()
            );

    /**
     * Who made this weapon: a player's name, or {@link net.frostytrix.fletcherstrestle.component.MakersStamp#VILLAGE}
     * for one bought from a Fletcher. Shown on the tooltip; survives restringing and the Crossbow Bench.
     */
    public static final Supplier<DataComponentType<String>> CRAFTED_BY =
            DATA_COMPONENT_TYPES.register("crafted_by", () ->
                    DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .build()
            );

    /** A bow's tuning before Tinker's Mark was applied, so removal can undo it. */
    public static final Supplier<DataComponentType<Float>> TUNING_BEFORE_MARK =
            DATA_COMPONENT_TYPES.register("tuning_before_mark", () ->
                    DataComponentType.<Float>builder()
                            .persistent(Codec.FLOAT)
                            .networkSynchronized(ByteBufCodecs.FLOAT)
                            .build()
            );

    public static final Supplier<DataComponentType<Integer>> QUIVER_SELECTED_SLOT =
            DATA_COMPONENT_TYPES.register("quiver_selected_slot",
                    () -> DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.INT)
                            .build());

    public static final RegistryEntry<DataComponentType<?>, DataComponentType<Integer>> MAX_QUIVER_SLOTS =
            DATA_COMPONENT_TYPES.register("max_quiver_slots", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    // Stored on the Eagle Whistle item: UUID of the specific eagle the
    // whistle is bound to (or absent if it targets all owned eagles in range).
    public static final Supplier<DataComponentType<UUID>> BOUND_EAGLE =
            DATA_COMPONENT_TYPES.register("bound_eagle", () ->
                    DataComponentType.<UUID>builder()
                            .persistent(UUIDUtil.CODEC)
                            .networkSynchronized(UUIDUtil.STREAM_CODEC)
                            .build());

    // Crossbow attachment: id of the installed attachment def, resolved against the
    // crossbow_attachment datapack registry at aim/fire time. One universal slot, so one id.
    public static final Supplier<DataComponentType<ResourceLocation>> CROSSBOW_ATTACHMENT =
            DATA_COMPONENT_TYPES.register("crossbow_attachment", () ->
                    DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ResourceLocation.STREAM_CODEC)
                            .build());

    // Damage value the attachment item (e.g. the bayonet sword) had when it was
    // installed. Kept so the sword can be handed back at its original wear and
    // can never be repaired by re-installing. (We store the int rather than the
    // ItemStack itself: ItemStack isn't a legal data-component value.)
    public static final Supplier<DataComponentType<Integer>> CROSSBOW_ATTACHMENT_DAMAGE =
            DATA_COMPONENT_TYPES.register("crossbow_attachment_damage", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    /** A Bolt Warden statue's warden: its wood, logs, health and owner. */
    public static final Supplier<DataComponentType<WardenData>> WARDEN =
            DATA_COMPONENT_TYPES.register("warden", () ->
                    DataComponentType.<WardenData>builder()
                            .persistent(WardenData.CODEC)
                            .networkSynchronized(WardenData.STREAM_CODEC)
                            .build());

    /** Garrison Orders: on the sheet, and on a statue's item once a warden has been given them. */
    public static final Supplier<DataComponentType<GarrisonOrders>> ORDERS =
            DATA_COMPONENT_TYPES.register("orders", () ->
                    DataComponentType.<GarrisonOrders>builder()
                            .persistent(GarrisonOrders.CODEC)
                            .networkSynchronized(GarrisonOrders.STREAM_CODEC)
                            .build());

    public static void register() {
    }
}