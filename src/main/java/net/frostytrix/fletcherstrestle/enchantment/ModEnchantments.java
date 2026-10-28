package net.frostytrix.fletcherstrestle.enchantment;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public class ModEnchantments {
    public static final ResourceKey<Enchantment> PHOTOSYNTHESIS = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "photosynthesis")
    );

    public static final ResourceKey<Enchantment> BIOLUMINESCENCE = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "bioluminescence")
    );

    public static final ResourceKey<Enchantment> GALE_FORCE = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "gale_force")
    );

    /** Adds a little tuning to a bow, baked in when applied and undone when removed. */
    public static final ResourceKey<Enchantment> TINKERS_MARK = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "tinkers_mark")
    );

    /** Advances the quiver to the next arrow type after every shot. */
    public static final ResourceKey<Enchantment> QUICK_NOCK = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "quick_nock")
    );

    /** Consecutive hits build damage; a shot that misses resets it. */
    public static final ResourceKey<Enchantment> FOLLOW_THROUGH = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "follow_through")
    );

    /** Quiver: picked-up arrows go straight into it. */
    public static final ResourceKey<Enchantment> GATHERING = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "gathering")
    );

    /** Quiver: merges matching arrows and packs them to the front, empty slots last. */
    public static final ResourceKey<Enchantment> SORTING = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "sorting")
    );

    /** Whether {@code stack} carries the enchantment, read from the stack alone, without a registry. */
    public static boolean has(net.minecraft.world.item.ItemStack stack, ResourceKey<Enchantment> enchantment) {
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(enchantment)) {
                return true;
            }
        }
        return false;
    }

    public static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<Item> items = context.lookup(Registries.ITEM);

        context.register(PHOTOSYNTHESIS, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE), // supported_items
                        2, // weight
                        3, // max_level
                        Enchantment.dynamicCost(10, 5), // min_cost
                        Enchantment.dynamicCost(60, 5), // max_cost
                        4, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(PHOTOSYNTHESIS.location()));

        context.register(BIOLUMINESCENCE, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE), // supported_items
                        2, // weight
                        1, // max_level
                        Enchantment.dynamicCost(10, 5), // min_cost
                        Enchantment.dynamicCost(20, 5), // max_cost
                        1, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(BIOLUMINESCENCE.location()));

        context.register(GALE_FORCE, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                        2, // weight
                        3, // max_level
                        Enchantment.dynamicCost(15, 10), // min_cost
                        Enchantment.dynamicCost(65, 10), // max_cost
                        4, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(GALE_FORCE.location()));

        context.register(TINKERS_MARK, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                        1, // weight: rare, it touches the mod's signature stat
                        5, // max_level
                        Enchantment.dynamicCost(20, 9),
                        Enchantment.dynamicCost(70, 9),
                        6, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(TINKERS_MARK.location()));

        context.register(QUICK_NOCK, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                        3, // weight
                        1, // max_level
                        Enchantment.dynamicCost(12, 6),
                        Enchantment.dynamicCost(45, 6),
                        2, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(QUICK_NOCK.location()));

        // The quiver enchantments do their work from the inventory, so the slot
        // they count in doesn't matter: ANY.
        context.register(GATHERING, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(net.frostytrix.fletcherstrestle.tags.ModTags.Items.QUIVER_ENCHANTABLE),
                        2, // weight
                        1, // max_level
                        Enchantment.dynamicCost(15, 9),
                        Enchantment.dynamicCost(65, 9),
                        4, // anvil_cost
                        EquipmentSlotGroup.ANY
                )
        ).build(GATHERING.location()));

        context.register(SORTING, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(net.frostytrix.fletcherstrestle.tags.ModTags.Items.QUIVER_ENCHANTABLE),
                        5, // weight
                        1, // max_level
                        Enchantment.dynamicCost(5, 9),
                        Enchantment.dynamicCost(55, 9),
                        2, // anvil_cost
                        EquipmentSlotGroup.ANY
                )
        ).build(SORTING.location()));

        context.register(FOLLOW_THROUGH, Enchantment.enchantment(
                Enchantment.definition(
                        items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                        2, // weight
                        3, // max_level
                        Enchantment.dynamicCost(15, 9),
                        Enchantment.dynamicCost(65, 9),
                        4, // anvil_cost
                        EquipmentSlotGroup.MAINHAND,
                        EquipmentSlotGroup.OFFHAND
                )
        ).build(FOLLOW_THROUGH.location()));
    }
}