package net.frostytrix.fletcherstrestle.item;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.item.custom.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FletcherTrestle.MOD_ID);

    // The Knife
    public static final DeferredItem<Item> DRAWKNIFE = ITEMS.register("drawknife",
            () -> new Item(new Item.Properties().durability(250)));

    // Crossbow attachment: magazine (placeholder texture). The scope attachment
    // reuses the vanilla spyglass, so no separate item is needed for it.
    public static final DeferredItem<Item> MAGAZINE = ITEMS.register("magazine",
            () -> new Item(new Item.Properties()));

    // Limbs
    public static final DeferredItem<Item> ROUGH_OAK_LIMB = ITEMS.register("rough_oak_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_OAK_LIMB = ITEMS.register("pliable_oak_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_SPRUCE_LIMB = ITEMS.register("rough_spruce_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_SPRUCE_LIMB = ITEMS.register("pliable_spruce_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_BIRCH_LIMB = ITEMS.register("rough_birch_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_BIRCH_LIMB = ITEMS.register("pliable_birch_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_JUNGLE_LIMB = ITEMS.register("rough_jungle_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_JUNGLE_LIMB = ITEMS.register("pliable_jungle_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_ACACIA_LIMB = ITEMS.register("rough_acacia_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_ACACIA_LIMB = ITEMS.register("pliable_acacia_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_DARK_OAK_LIMB = ITEMS.register("rough_dark_oak_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_DARK_OAK_LIMB = ITEMS.register("pliable_dark_oak_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_MANGROVE_LIMB = ITEMS.register("rough_mangrove_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_MANGROVE_LIMB = ITEMS.register("pliable_mangrove_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_CHERRY_LIMB = ITEMS.register("rough_cherry_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_CHERRY_LIMB = ITEMS.register("pliable_cherry_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_PALE_OAK_LIMB = ITEMS.register("rough_pale_oak_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_PALE_OAK_LIMB = ITEMS.register("pliable_pale_oak_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_CRIMSON_LIMB = ITEMS.register("rough_crimson_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_CRIMSON_LIMB = ITEMS.register("pliable_crimson_limb",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ROUGH_WARPED_LIMB = ITEMS.register("rough_warped_limb",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PLIABLE_WARPED_LIMB = ITEMS.register("pliable_warped_limb",
            () -> new Item(new Item.Properties()));


    // Risers
    public static final DeferredItem<Item> WOOD_RISER = ITEMS.register("wood_riser",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> IRON_RISER = ITEMS.register("iron_riser",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> COPPER_RISER = ITEMS.register("copper_riser",
            () -> new Item(new Item.Properties()));


    // Flax

    public static final DeferredItem<Item> FLAX_SEEDS = ITEMS.register("flax_seeds",
            () -> new ItemNameBlockItem(ModBlocks.FLAX_CROP.get(), new Item.Properties()));

    public static final DeferredItem<Item> FLAX = ITEMS.register("flax",
            () -> new Item(new Item.Properties()));


    public static final DeferredItem<Item> MODULAR_BOW = ITEMS.register("modular_bow",
            () -> new ModularBowItem(new Item.Properties().durability(384)));

    public static final DeferredItem<Item> MODULAR_CROSSBOW = ITEMS.register("modular_crossbow",
            () -> new ModularCrossbowItem(new Item.Properties().durability(384)));

    public static final DeferredItem<Item> MECHANICAL_TRIGGER = ITEMS.register("mechanical_trigger",
            () -> new Item(new Item.Properties()));

    // Strings
    public static final DeferredItem<Item> HIGH_TENSION_STRING = ITEMS.register("high_tension_string",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> FLAX_STRING = ITEMS.register("flax_string",
            () -> new Item(new Item.Properties()));

    // Coloured feathers: alternate fletchings (same stats as a plain feather).
    // Drop from parrots (red/blue/green/cyan/light_gray by colour) and the eagle (brown).
    public static final DeferredItem<Item> RED_FEATHER = ITEMS.register("red_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BLUE_FEATHER = ITEMS.register("blue_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> GREEN_FEATHER = ITEMS.register("green_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> CYAN_FEATHER = ITEMS.register("cyan_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LIGHT_GRAY_FEATHER = ITEMS.register("light_gray_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BROWN_FEATHER = ITEMS.register("brown_feather",
            () -> new Item(new Item.Properties()));

    // The Hunt: what deer and pheasants give up. Sinew strings bows and garlands,
    // antler tips arrows or grinds into bone meal, the pheasant's barred tail
    // feathers fletch arrows and dress garlands, and the meat feeds you or an eagle.
    public static final DeferredItem<Item> SINEW = ITEMS.register("sinew",
            () -> new Item(new Item.Properties()));
    // Placeable: on the ground or a wall, see AntlerBlock.
    public static final DeferredItem<Item> ANTLER = ITEMS.register("antler",
            () -> new net.minecraft.world.item.BlockItem(net.frostytrix.fletcherstrestle.block.ModBlocks.ANTLER.get(),
                    new Item.Properties()));
    public static final DeferredItem<Item> PHEASANT_FEATHER = ITEMS.register("pheasant_feather",
            () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> VENISON = ITEMS.register("venison",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(3).saturationModifier(0.3f).build())));
    public static final DeferredItem<Item> COOKED_VENISON = ITEMS.register("cooked_venison",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(8).saturationModifier(0.8f).build())));
    public static final DeferredItem<Item> PHEASANT = ITEMS.register("pheasant",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.3f).build())));
    public static final DeferredItem<Item> COOKED_PHEASANT = ITEMS.register("cooked_pheasant",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(6).saturationModifier(0.7f).build())));

    // Hunting garb: hides a hunter from mobs and game (see hunt/Concealment).
    public static final DeferredItem<Item> HUNTERS_HOOD = ITEMS.register("hunters_hood",
            () -> new net.minecraft.world.item.ArmorItem(ModArmorMaterials.HUNTERS_GARB,
                    net.minecraft.world.item.ArmorItem.Type.HELMET,
                    new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(5))));
    public static final DeferredItem<Item> HUNTERS_CLOAK = ITEMS.register("hunters_cloak",
            () -> new net.minecraft.world.item.ArmorItem(ModArmorMaterials.HUNTERS_GARB,
                    net.minecraft.world.item.ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE.getDurability(5))));

    // Arrows

    public static final DeferredItem<Item> MODULAR_ARROW = ITEMS.register("modular_arrow",
            () -> new ModularArrowItem(new Item.Properties()));

    public static final DeferredItem<Item> WEIGHTED_HOOK = ITEMS.register("weighted_hook",
            () -> new Item(new Item.Properties()));

    // Leather, iron, diamond, netherite: each tier holds more arrow types, and
    // each upgrade keeps the quiver's arrows, enchantments and dye.
    public static final DeferredItem<Item> LEATHER_QUIVER = ITEMS.register("leather_quiver",
            () -> new ModularQuiverItem(new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.MAX_QUIVER_SLOTS.get(), 3), 15));

    public static final DeferredItem<Item> IRON_QUIVER = ITEMS.register("iron_quiver",
            () -> new ModularQuiverItem(new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.MAX_QUIVER_SLOTS.get(), 5), 9));

    public static final DeferredItem<Item> DIAMOND_QUIVER = ITEMS.register("diamond_quiver",
            () -> new ModularQuiverItem(new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.MAX_QUIVER_SLOTS.get(), 6), 10));

    public static final DeferredItem<Item> NETHERITE_QUIVER = ITEMS.register("netherite_quiver",
            () -> new ModularQuiverItem(new Item.Properties().stacksTo(1).fireResistant()
                    .component(ModDataComponents.MAX_QUIVER_SLOTS.get(), 7), 15));


    // Bunting strung between two nails. Its colours come from the feathers it
    // was woven from, stored in the GARLAND_COLOURS component.
    public static final DeferredItem<Item> GARLAND = ITEMS.register("garland",
            () -> new GarlandItem(new Item.Properties()));

    public static final DeferredItem<Item> FLETCHER_GUIDE = ITEMS.register("fletcher_guide",
            () -> new FletcherGuideItem(new Item.Properties().stacksTo(1)));


    public static final DeferredItem<Item> HEAVY_DUMMY_ITEM = ITEMS.register("heavy_dummy",
            () -> new HeavyDummyItem(new Item.Properties()));


    public static final DeferredItem<Item> GARRISON_GOLEM_SPAWN_EGG = ITEMS.register("garrison_golem_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.GARRISON_GOLEM, 0xC9A66B, 0x6E6E6E, new Item.Properties()));
    public static final DeferredItem<Item> DEER_SPAWN_EGG = ITEMS.register("deer_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.DEER, 0x9A6A40, 0xEAE0CF, new Item.Properties()));
    public static final DeferredItem<Item> PHEASANT_SPAWN_EGG = ITEMS.register("pheasant_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.PHEASANT, 0xB05A22, 0x1F4D2E, new Item.Properties()));
    public static final DeferredItem<Item> EAGLE_SPAWN_EGG = ITEMS.register("eagle_spawn_egg", () -> new SpawnEggItem(ModEntities.EAGLE.get(), 0x5C4033, 0xF5C842, new Item.Properties()));

    public static final DeferredItem<Item> EAGLE_WHISTLE = ITEMS.register("eagle_whistle",
            () -> new EagleWhistleItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> EAGLE_EGG = ITEMS.register("eagle_egg",
            () -> new EagleEggItem(new Item.Properties().stacksTo(16)));


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
