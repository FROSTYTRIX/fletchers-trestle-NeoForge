package net.frostytrix.fletcherstrestle.neoforge.platform;

import com.mojang.blaze3d.platform.InputConstants;
import net.frostytrix.fletcherstrestle.client.ClientPlatform;
import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.frostytrix.fletcherstrestle.neoforge.storage.NeoForgeFluids;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.fluids.FluidStack;

public class NeoForgeClientPlatform implements ClientPlatform {
    @Override
    public KeyMapping inGameKey(String name, InputConstants.Type type, int key, String category) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, type, key, category);
    }

    @Override
    public TextureAtlasSprite fluidSprite(LiquidStack fluid) {
        FluidStack stack = NeoForgeFluids.toNeo(fluid);
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(IClientFluidTypeExtensions.of(stack.getFluid()).getStillTexture(stack));
    }

    @Override
    public int fluidTint(LiquidStack fluid) {
        FluidStack stack = NeoForgeFluids.toNeo(fluid);
        return IClientFluidTypeExtensions.of(stack.getFluid()).getTintColor(stack);
    }

    @Override
    public BakedModel standaloneModel(ResourceLocation id) {
        return Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id));
    }

    @Override
    public Screen configScreen(Screen parent) {
        return new ConfigurationScreen(ModList.get().getModContainerById(FletcherTrestle.MOD_ID).orElseThrow(), parent);
    }
}
