package net.frostytrix.fletcherstrestle.datagen;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, FletcherTrestle.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(ModItems.GARLAND.get());
        basicItem(ModItems.PLIABLE_OAK_LIMB.get());
        basicItem(ModItems.ROUGH_OAK_LIMB.get());

        basicItem(ModItems.PLIABLE_SPRUCE_LIMB.get());
        basicItem(ModItems.ROUGH_SPRUCE_LIMB.get());

        basicItem(ModItems.PLIABLE_BIRCH_LIMB.get());
        basicItem(ModItems.ROUGH_BIRCH_LIMB.get());

        basicItem(ModItems.PLIABLE_JUNGLE_LIMB.get());
        basicItem(ModItems.ROUGH_JUNGLE_LIMB.get());

        basicItem(ModItems.PLIABLE_ACACIA_LIMB.get());
        basicItem(ModItems.ROUGH_ACACIA_LIMB.get());

        basicItem(ModItems.PLIABLE_DARK_OAK_LIMB.get());
        basicItem(ModItems.ROUGH_DARK_OAK_LIMB.get());

        basicItem(ModItems.PLIABLE_MANGROVE_LIMB.get());
        basicItem(ModItems.ROUGH_MANGROVE_LIMB.get());

        basicItem(ModItems.PLIABLE_CHERRY_LIMB.get());
        basicItem(ModItems.ROUGH_CHERRY_LIMB.get());

        basicItem(ModItems.PLIABLE_PALE_OAK_LIMB.get());
        basicItem(ModItems.ROUGH_PALE_OAK_LIMB.get());

        basicItem(ModItems.PLIABLE_CRIMSON_LIMB.get());
        basicItem(ModItems.ROUGH_CRIMSON_LIMB.get());

        basicItem(ModItems.PLIABLE_WARPED_LIMB.get());
        basicItem(ModItems.ROUGH_WARPED_LIMB.get());

        basicItem(ModItems.WOOD_RISER.get());
        basicItem(ModItems.IRON_RISER.get());
        basicItem(ModItems.COPPER_RISER.get());

        basicItem(ModItems.HIGH_TENSION_STRING.get());
        basicItem(ModItems.FLAX.get());
        basicItem(ModItems.FLAX_SEEDS.get());
        basicItem(ModItems.FLAX_STRING.get());
        handheldItem(ModItems.DRAWKNIFE.get());

        quiver(ModItems.LEATHER_QUIVER.get(), false);
        quiver(ModItems.IRON_QUIVER.get(), true);
        quiver(ModItems.DIAMOND_QUIVER.get(), true);
        quiver(ModItems.NETHERITE_QUIVER.get(), true);
        basicItem(ModItems.MECHANICAL_TRIGGER.get());
        basicItem(ModItems.GARRISON_ORDERS.get());
        basicItem(ModItems.HEAVY_DUMMY_ITEM.get());
        basicItem(ModItems.WEIGHTED_HOOK.get());

        basicItem(ModItems.RED_FEATHER.get());
        basicItem(ModItems.BLUE_FEATHER.get());
        basicItem(ModItems.GREEN_FEATHER.get());
        basicItem(ModItems.CYAN_FEATHER.get());
        basicItem(ModItems.LIGHT_GRAY_FEATHER.get());
        basicItem(ModItems.BROWN_FEATHER.get());
        basicItem(ModItems.PHEASANT_FEATHER.get());
        basicItem(ModItems.SINEW.get());
        basicItem(ModItems.VENISON.get());
        basicItem(ModItems.COOKED_VENISON.get());
        basicItem(ModItems.PHEASANT.get());
        basicItem(ModItems.COOKED_PHEASANT.get());
        // Like leather armour: a dyed layer, then the leaves over it.
        for (Item garb : new Item[]{ModItems.HUNTERS_HOOD.get(), ModItems.HUNTERS_CLOAK.get()}) {
            String name = BuiltInRegistries.ITEM.getKey(garb).getPath();
            withExistingParent(name, mcLoc("item/generated"))
                    .texture("layer0", modLoc("item/" + name))
                    .texture("layer1", modLoc("item/" + name + "_overlay"));
        }
    }

    /**
     * A quiver's layers, read by QuiverBakedModel: back and front as painted for
     * an undyed quiver, then greyscale back and front for the dye to tint, then
     * the metal fittings, which stay their own colour.
     */
    private void quiver(Item item, boolean metal) {
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        var model = withExistingParent(name, mcLoc("item/generated"))
                .texture("layer0", modLoc("item/" + name + "_back"))
                .texture("layer1", modLoc("item/" + name + "_front"))
                .texture("layer2", modLoc("item/" + name + "_back_dye"))
                .texture("layer3", modLoc("item/" + name + "_front_dye"));
        if (metal) {
            model.texture("layer4", modLoc("item/" + name + "_detail"));
        }
    }
}
