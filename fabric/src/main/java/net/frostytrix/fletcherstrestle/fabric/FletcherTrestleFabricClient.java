package net.frostytrix.fletcherstrestle.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.client.ConfigScreenFactoryRegistry;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.client.ClientKeybinds;
import net.frostytrix.fletcherstrestle.client.ClientPlatform;
import net.frostytrix.fletcherstrestle.client.ModClient;
import net.frostytrix.fletcherstrestle.client.QuiverHudOverlay;
import net.frostytrix.fletcherstrestle.client.ShowcaseHealth;
import net.frostytrix.fletcherstrestle.entity.client.AntlerItemRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.WardenStatueItemRenderer;
import net.frostytrix.fletcherstrestle.fabric.client.FabricModels;
import net.frostytrix.fletcherstrestle.fabric.platform.FabricClientNetwork;
import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.frostytrix.fletcherstrestle.fluid.ModFluids;
import net.frostytrix.fletcherstrestle.fluid.PotionFluid;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

/** The mod's client entry point on Fabric: Fabric API's client registries, fed from {@link ModClient}. */
public class FletcherTrestleFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricClientNetwork.init();

        ModClient.renderers(new ModClient.RendererSink() {
            @Override
            public <T extends Entity> void entity(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                EntityRendererRegistry.register(type, provider);
            }

            @Override
            public <T extends BlockEntity> void blockEntity(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider) {
                BlockEntityRenderers.register(type, provider);
            }
        });
        ModClient.layerDefinitions((layer, definition) -> EntityModelLayerRegistry.registerModelLayer(layer, definition::get));
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer player) {
                ModClient.playerLayers(player, context.getItemRenderer());
            }
        });
        ModClient.screens(new ModClient.ScreenSink() {
            @Override
            public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
                    MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> screen) {
                MenuScreens.register(type, screen);
            }
        });
        ClientKeybinds.all().forEach(KeyBindingHelper::registerKeyBinding);
        HudRenderCallback.EVENT.register(QuiverHudOverlay::render);
        HudRenderCallback.EVENT.register(ShowcaseHealth::render);
        ModClient.itemProperties(ItemProperties::register);
        ModClient.itemColors(ColorProviderRegistry.ITEM::register);
        ModClient.blockColors(ColorProviderRegistry.BLOCK::register);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ModClient.clientTick());
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> ModClient.afterTranslucentBlocks());

        // NeoForge reads these from the models' render_type; Fabric needs to be told.
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                ModBlocks.FLAX_CROP.get(), ModBlocks.STEAM_BOX.get(), ModBlocks.ARROW_SLIT.get());

        // The antler item is drawn from the deer's own antler model.
        AntlerItemRenderer antler = new AntlerItemRenderer();
        BuiltinItemRendererRegistry.INSTANCE.register(ModItems.ANTLER.get(), antler::renderByItem);
        // A picked-up warden statue is drawn as the warden in its pose.
        WardenStatueItemRenderer statue = new WardenStatueItemRenderer();
        BuiltinItemRendererRegistry.INSTANCE.register(ModItems.WARDEN_STATUE.get(), statue::renderByItem);

        FabricModels.register();

        // The liquid potion looks like water, tinted the stored potion's colour.
        FluidRenderHandlerRegistry.INSTANCE.register(ModFluids.LIQUID_POTION_SOURCE.get(), ModFluids.LIQUID_POTION_FLOWING.get(),
                new SimpleFluidRenderHandler(ResourceLocation.withDefaultNamespace("block/water_still"),
                        ResourceLocation.withDefaultNamespace("block/water_flow")));
        FluidVariantRenderHandler potion = new FluidVariantRenderHandler() {
            @Override
            public int getColor(FluidVariant variant, @Nullable BlockAndTintGetter view, @Nullable BlockPos pos) {
                return PotionFluid.tint(new LiquidStack(variant.getFluid(), 1, variant.getComponents()));
            }
        };
        FluidVariantRendering.register(ModFluids.LIQUID_POTION_SOURCE.get(), potion);
        FluidVariantRendering.register(ModFluids.LIQUID_POTION_FLOWING.get(), potion);

        // Mod Menu's config button (through Forge Config API Port) opens the same screen as NeoForge's Mods screen.
        ConfigScreenFactoryRegistry.INSTANCE.register(FletcherTrestle.MOD_ID, (id, parent) -> ClientPlatform.INSTANCE.configScreen(parent));
    }
}
