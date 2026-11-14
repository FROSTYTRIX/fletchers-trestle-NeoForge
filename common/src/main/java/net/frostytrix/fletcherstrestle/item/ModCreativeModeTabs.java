package net.frostytrix.fletcherstrestle.item;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.component.ArrowAssembly;
import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.frostytrix.fletcherstrestle.registry.Registrar;

import java.util.function.Supplier;

public class ModCreativeModeTabs {
    public static final Registrar<CreativeModeTab> CREATIVE_MODE_TAB = Registrar.create(Registries.CREATIVE_MODE_TAB);

    public static final Supplier<CreativeModeTab> FLETCHERS_TRESTLE_TAB = CREATIVE_MODE_TAB.register("fletchers_trestle_tab",
            () -> Services.PLATFORM.creativeTab(ResourceLocation.fromNamespaceAndPath("minecraft", "spawn_eggs"))
                    .icon(() -> new ItemStack(ModItems.MODULAR_BOW.get()))
                    .title(Component.translatable("creative_tab.fletcherstrestle.fletchers_trestle_tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModBlocks.STEAM_BOX);
                        output.accept(ModBlocks.SHAVING_HORSE);
                        output.accept(ModBlocks.DIPPING_VAT);
                        output.accept(ModBlocks.ARCHERY_TARGET);
                        output.accept(ModBlocks.ARROW_SLIT);

                        output.accept(ModItems.DRAWKNIFE.get());

                        output.accept(ModItems.ROUGH_OAK_LIMB.get());
                        output.accept(ModItems.PLIABLE_OAK_LIMB.get());

                        output.accept(ModItems.ROUGH_SPRUCE_LIMB.get());
                        output.accept(ModItems.PLIABLE_SPRUCE_LIMB.get());

                        output.accept(ModItems.ROUGH_BIRCH_LIMB.get());
                        output.accept(ModItems.PLIABLE_BIRCH_LIMB.get());

                        output.accept(ModItems.ROUGH_JUNGLE_LIMB.get());
                        output.accept(ModItems.PLIABLE_JUNGLE_LIMB.get());

                        output.accept(ModItems.ROUGH_ACACIA_LIMB.get());
                        output.accept(ModItems.PLIABLE_ACACIA_LIMB.get());

                        output.accept(ModItems.ROUGH_DARK_OAK_LIMB.get());
                        output.accept(ModItems.PLIABLE_DARK_OAK_LIMB.get());

                        output.accept(ModItems.ROUGH_MANGROVE_LIMB.get());
                        output.accept(ModItems.PLIABLE_MANGROVE_LIMB.get());

                        output.accept(ModItems.ROUGH_CHERRY_LIMB.get());
                        output.accept(ModItems.PLIABLE_CHERRY_LIMB.get());

                        output.accept(ModItems.ROUGH_PALE_OAK_LIMB.get());
                        output.accept(ModItems.PLIABLE_PALE_OAK_LIMB.get());

                        output.accept(ModItems.ROUGH_CRIMSON_LIMB.get());
                        output.accept(ModItems.PLIABLE_CRIMSON_LIMB.get());

                        output.accept(ModItems.ROUGH_WARPED_LIMB.get());
                        output.accept(ModItems.PLIABLE_WARPED_LIMB.get());


                        output.accept(ModItems.WOOD_RISER.get());
                        output.accept(ModItems.IRON_RISER.get());
                        output.accept(ModItems.COPPER_RISER.get());


                        output.accept(ModItems.HIGH_TENSION_STRING.get());

                        output.accept(ModItems.FLAX_STRING.get());
                        output.accept(ModItems.FLAX.get());
                        output.accept(ModItems.FLAX_SEEDS.get());

                        output.accept(ModItems.RED_FEATHER.get());
                        output.accept(ModItems.BLUE_FEATHER.get());
                        output.accept(ModItems.GREEN_FEATHER.get());
                        output.accept(ModItems.CYAN_FEATHER.get());
                        output.accept(ModItems.LIGHT_GRAY_FEATHER.get());
                        output.accept(ModItems.BROWN_FEATHER.get());
                        output.accept(ModItems.PHEASANT_FEATHER.get());
                        output.accept(ModItems.SINEW.get());
                        output.accept(ModItems.ANTLER.get());
                        output.accept(ModItems.VENISON.get());
                        output.accept(ModItems.COOKED_VENISON.get());
                        output.accept(ModItems.PHEASANT.get());
                        output.accept(ModItems.COOKED_PHEASANT.get());
                        output.accept(net.frostytrix.fletcherstrestle.block.ModBlocks.RANGE_POST.get());
                        output.accept(ModItems.HUNTERS_HOOD.get());
                        output.accept(ModItems.HUNTERS_CLOAK.get());

                        ItemStack modularBowDisplay = new ItemStack(ModItems.MODULAR_BOW.get());
                        ItemStack modularCrossowDisplay = new ItemStack(ModItems.MODULAR_CROSSBOW.get());
                        ItemStack modularArrowDisplay = new ItemStack(ModItems.MODULAR_ARROW.get());


                        modularBowDisplay.set(ModDataComponents.BOW_ASSEMBLY.get(),
                                new BowAssembly("Oak", "Wood", "Spider", 1.0f));
                        output.accept(modularBowDisplay);

                        modularArrowDisplay.set(ModDataComponents.ARROW_ASSEMBLY.get(),
                                new ArrowAssembly("flint", "oak", "feather"));
                        output.accept(modularArrowDisplay);

                        // Creative-only spectacle: black-hole arrow.
                        ItemStack blackHoleArrow = new ItemStack(ModItems.MODULAR_ARROW.get());
                        blackHoleArrow.set(ModDataComponents.ARROW_ASSEMBLY.get(),
                                new ArrowAssembly("black_hole", "oak", "feather"));
                        output.accept(blackHoleArrow);

                        output.accept(ModItems.WEIGHTED_HOOK.get());
                        output.accept(ModBlocks.ROPE.get());

                        output.accept(ModItems.MECHANICAL_TRIGGER.get());
                        modularCrossowDisplay.set(ModDataComponents.BOW_ASSEMBLY.get(),
                                new BowAssembly("Oak", "Wood", "Spider", 1.0f));
                        output.accept(modularCrossowDisplay);


                        output.accept(ModItems.LEATHER_QUIVER.get());
                        output.accept(ModItems.IRON_QUIVER.get());
                        output.accept(ModItems.DIAMOND_QUIVER.get());
                        output.accept(ModItems.NETHERITE_QUIVER.get());
                        output.accept(ModItems.FLETCHER_GUIDE.get());
                        output.accept(ModItems.HEAVY_DUMMY_ITEM.get());

                        output.accept(ModBlocks.EAGLE_PERCH);
                        output.accept(ModBlocks.EAGLE_NEST);
                        output.accept(ModItems.EAGLE_EGG.get());
                        output.accept(ModItems.EAGLE_SPAWN_EGG.get());
                        output.accept(ModItems.EAGLE_WHISTLE.get());

                        output.accept(ModItems.MAGAZINE.get());
                        output.accept(ModBlocks.CROSSBOW_BENCH);
                        output.accept(ModBlocks.EMPLACEMENT);
                        output.accept(ModItems.WARDEN_STATUE.get());
                        output.accept(ModItems.GARRISON_ORDERS.get());
                        output.accept(ModItems.GARRISON_GOLEM_SPAWN_EGG.get());
                        output.accept(ModItems.DEER_SPAWN_EGG.get());
                        output.accept(ModItems.PHEASANT_SPAWN_EGG.get());

                    })
                    .build());

    /**
     * Decoration tab: the linen textile family and other furnishing blocks.
     * Kept separate so 68 linen blocks don't bury the archery gear.
     */
    public static final Supplier<CreativeModeTab> DECORATIONS_TAB = CREATIVE_MODE_TAB.register("decorations_tab",
            () -> Services.PLATFORM.creativeTab(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "fletchers_trestle_tab"))
                    .icon(() -> new ItemStack(ModBlocks.LINEN.block().get()))
                    .title(Component.translatable("creative_tab.fletcherstrestle.decorations_tab"))
                    .displayItems((itemDisplayParameters, output) -> {
                        output.accept(ModBlocks.WEAPON_RACK);
                        output.accept(ModBlocks.NAIL);
                        output.accept(ModItems.GARLAND.get());

                        // Linen, grouped colour by colour: block, stairs, slab, carpet.
                        for (ModBlocks.LinenSet set : ModBlocks.allLinenSets()) {
                            output.accept(set.block().get());
                            output.accept(set.stairs().get());
                            output.accept(set.slab().get());
                            output.accept(set.carpet().get());
                        }
                    })
                    .build());


    public static void register() {
    }
}
