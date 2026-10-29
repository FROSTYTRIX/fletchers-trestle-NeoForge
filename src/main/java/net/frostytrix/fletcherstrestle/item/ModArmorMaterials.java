package net.frostytrix.fletcherstrestle.item;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, FletcherTrestle.MOD_ID);

    /**
     * Hunting garb: linen worked with leaves, as tough as leather. The first layer
     * takes dye like leather armour; the overlay is the leaves, which keep their
     * own green. Mended with linen.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HUNTERS_GARB = ARMOR_MATERIALS.register("hunters_garb",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.HELMET, 1);
                        defense.put(ArmorItem.Type.CHESTPLATE, 3);
                        defense.put(ArmorItem.Type.LEGGINGS, 2);
                        defense.put(ArmorItem.Type.BOOTS, 1);
                        defense.put(ArmorItem.Type.BODY, 3);
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(ModTags.Items.LINEN),
                    List.of(
                            new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "hunters_garb"), "", true),
                            new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "hunters_garb"), "_overlay", false)),
                    0.0f,
                    0.0f));

    public static Holder<ArmorMaterial> huntersGarb() {
        return HUNTERS_GARB;
    }

    public static void register(IEventBus bus) {
        ARMOR_MATERIALS.register(bus);
    }
}
