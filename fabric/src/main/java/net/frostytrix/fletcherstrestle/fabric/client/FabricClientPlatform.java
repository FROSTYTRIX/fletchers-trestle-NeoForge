package net.frostytrix.fletcherstrestle.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.frostytrix.fletcherstrestle.client.ClientPlatform;
import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class FabricClientPlatform implements ClientPlatform {
    private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");

    @Override
    public Screen configScreen(Screen parent) {
        return new ConfigurationScreen(FletcherTrestle.MOD_ID, parent); // Forge Config API Port's copy of NeoForge's
    }

    @Override
    public KeyMapping inGameKey(String name, InputConstants.Type type, int key, String category) {
        return new KeyMapping(name, type, key, category);
    }

    @Override
    public TextureAtlasSprite fluidSprite(LiquidStack fluid) {
        TextureAtlasSprite sprite = FluidVariantRendering.getSprite(variant(fluid));
        return sprite != null ? sprite
                : Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL);
    }

    @Override
    public int fluidTint(LiquidStack fluid) {
        return FluidVariantRendering.getColor(variant(fluid));
    }

    @Override
    public BakedModel standaloneModel(ResourceLocation id) {
        return ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id);
    }

    private static FluidVariant variant(LiquidStack fluid) {
        return FluidVariant.of(fluid.getFluid(), fluid.getComponentsPatch());
    }
}
