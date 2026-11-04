package net.frostytrix.fletcherstrestle.datagen;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends ItemTagsProvider {
    public ModItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, FletcherTrestle.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.Items.BOW_LIMBS)
                .add(ModItems.PLIABLE_OAK_LIMB.get())
                .add(ModItems.PLIABLE_SPRUCE_LIMB.get())
                .add(ModItems.PLIABLE_BIRCH_LIMB.get())
                .add(ModItems.PLIABLE_JUNGLE_LIMB.get())
                .add(ModItems.PLIABLE_ACACIA_LIMB.get())
                .add(ModItems.PLIABLE_DARK_OAK_LIMB.get())
                .add(ModItems.PLIABLE_MANGROVE_LIMB.get())
                .add(ModItems.PLIABLE_CHERRY_LIMB.get())
                .add(ModItems.PLIABLE_PALE_OAK_LIMB.get())
                .add(ModItems.PLIABLE_CRIMSON_LIMB.get())
                .add(ModItems.PLIABLE_WARPED_LIMB.get())
        ;

        tag(ModTags.Items.ROUGH_LIMBS)
                .add(ModItems.ROUGH_OAK_LIMB.get())
                .add(ModItems.ROUGH_SPRUCE_LIMB.get())
                .add(ModItems.ROUGH_BIRCH_LIMB.get())
                .add(ModItems.ROUGH_JUNGLE_LIMB.get())
                .add(ModItems.ROUGH_ACACIA_LIMB.get())
                .add(ModItems.ROUGH_DARK_OAK_LIMB.get())
                .add(ModItems.ROUGH_MANGROVE_LIMB.get())
                .add(ModItems.ROUGH_CHERRY_LIMB.get())
                .add(ModItems.ROUGH_PALE_OAK_LIMB.get())
                .add(ModItems.ROUGH_CRIMSON_LIMB.get())
                .add(ModItems.ROUGH_WARPED_LIMB.get())
        ;

        tag(ModTags.Items.BOW_RISERS)
                .add(ModItems.WOOD_RISER.get())
                .add(ModItems.COPPER_RISER.get())
                .add(ModItems.IRON_RISER.get())
        ;

        tag(ModTags.Items.GARLAND_STRINGS)
                .add(Items.STRING)
                .add(ModItems.FLAX_STRING.get())
                .add(ModItems.SINEW.get());

        tag(ModTags.Items.BOW_STRINGS)
                .add(ModItems.SINEW.get());

        tag(ModTags.Items.DEER_FOOD)
                .add(Items.APPLE)
                .add(Items.SWEET_BERRIES);

        tag(ModTags.Items.PHEASANT_FOOD)
                .add(ModItems.FLAX_SEEDS.get())
                .add(Items.WHEAT_SEEDS);

        // Raw meat and fish: what tames, heals and breeds an eagle.
        tag(ModTags.Items.EAGLE_FOOD)
                .add(Items.RABBIT)
                .add(Items.COD)
                .add(Items.SALMON)
                .add(ModItems.VENISON.get())
                .add(ModItems.PHEASANT.get());

        // The Hunt's meat in the shared meat tags: wolves eat it (minecraft:meat), and other mods'
        // recipes take it. A pheasant is poultry, so it also stands in for chicken.
        tag(ItemTags.MEAT)
                .add(ModItems.VENISON.get(), ModItems.COOKED_VENISON.get(), ModItems.PHEASANT.get(),
                        ModItems.COOKED_PHEASANT.get());
        tag(Tags.Items.FOODS_RAW_MEAT)
                .add(ModItems.VENISON.get(), ModItems.PHEASANT.get());
        tag(Tags.Items.FOODS_COOKED_MEAT)
                .add(ModItems.COOKED_VENISON.get(), ModItems.COOKED_PHEASANT.get());
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/raw_chicken")))
                .add(ModItems.PHEASANT.get());
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_chicken")))
                .add(ModItems.COOKED_PHEASANT.get());

        tag(ModTags.Items.MECHANISMS)
                .add(ModItems.MECHANICAL_TRIGGER.get());

        tag(ModTags.Items.QUIVERS)
                .add(ModItems.LEATHER_QUIVER.get())
                .add(ModItems.IRON_QUIVER.get())
                .add(ModItems.DIAMOND_QUIVER.get())
                .add(ModItems.NETHERITE_QUIVER.get());

        tag(ModTags.Items.QUIVER_ENCHANTABLE)
                .addTag(ModTags.Items.QUIVERS);

        // Serene Seasons shows these seasons on the seeds (the crop's block tags decide growth).
        for (String season : new String[]{"spring_crops", "summer_crops"}) {
            tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("sereneseasons", season)))
                    .add(ModItems.FLAX_SEEDS.get());
        }

        // Curios: quivers can be worn in the back slot (see compat/curios).
        tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "back")))
                .addTag(ModTags.Items.QUIVERS);

        // Vanilla's dye recipe and the cauldron's wash both read this tag. Every
        // quiver's leather takes the dye; on a bow it wraps the grip.
        tag(ItemTags.DYEABLE)
                .addTag(ModTags.Items.QUIVERS)
                .add(ModItems.MODULAR_BOW.get())
                .add(ModItems.HUNTERS_HOOD.get())
                .add(ModItems.HUNTERS_CLOAK.get());

        tag(ModTags.Items.HUNTING_GARB)
                .add(ModItems.HUNTERS_HOOD.get())
                .add(ModItems.HUNTERS_CLOAK.get());

        tag(ItemTags.HEAD_ARMOR)
                .add(ModItems.HUNTERS_HOOD.get());
        tag(ItemTags.CHEST_ARMOR)
                .add(ModItems.HUNTERS_CLOAK.get());

        tag(ModTags.Items.BOW_STRINGS)
                .add(Items.STRING)
                .add(ModItems.HIGH_TENSION_STRING.get())
                .add(ModItems.FLAX_STRING.get())
        ;

        tag(ModTags.Items.ARROW_HEADS)
                .add(Items.FLINT)
                .add(Items.IRON_INGOT)
                .add(Items.COPPER_INGOT)
                .add(Items.IRON_NUGGET)
                .add(Items.GOLD_INGOT)
                .add(Items.ECHO_SHARD)
                .add(ModItems.WEIGHTED_HOOK.get())
                .add(ModBlocks.ROPE.asItem())
                .add(Items.GLASS_BOTTLE)
        ;

        tag(ModTags.Items.ARROW_FLETCHING)
                .add(Items.FEATHER)
                .add(Items.FLINT)
                .add(Items.PHANTOM_MEMBRANE)
                .add(Items.LEATHER)
                .add(Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE)
                .add(Items.FEATHER)
        ;

        tag(ItemTags.ARROWS)
                .add(ModItems.MODULAR_ARROW.get());

        tag(ItemTags.CROSSBOW_ENCHANTABLE)
                .add(ModItems.MODULAR_CROSSBOW.get());

        tag(ItemTags.BOW_ENCHANTABLE)
                .add(ModItems.MODULAR_BOW.get());

        // Every linen block, so dye recipes can re-colour any of them, plus the
        // vanilla wool/carpet item tags so linen counts as wool to other recipes.
        var linen = tag(ModTags.Items.LINEN);
        var wool = tag(ItemTags.WOOL);
        var carpets = tag(ItemTags.WOOL_CARPETS);
        for (net.frostytrix.fletcherstrestle.block.ModBlocks.LinenSet set : ModBlocks.allLinenSets()) {
            linen.add(set.block().get().asItem());
            wool.add(set.block().get().asItem());
            carpets.add(set.carpet().get().asItem());
        }
    }
}
