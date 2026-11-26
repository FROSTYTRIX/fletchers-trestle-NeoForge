package net.frostytrix.fletcherstrestle.neoforge;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.ClientKeybinds;
import net.frostytrix.fletcherstrestle.client.ModClient;
import net.frostytrix.fletcherstrestle.client.QuiverHudOverlay;
import net.frostytrix.fletcherstrestle.client.ShowcaseHealth;
import net.frostytrix.fletcherstrestle.client.model.ArrowSlitBakedModel;
import net.frostytrix.fletcherstrestle.client.model.ModularModelLoader;
import net.frostytrix.fletcherstrestle.client.model.QuiverBakedModel;
import net.frostytrix.fletcherstrestle.entity.client.AntlerItemRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.WardenStatueItemRenderer;
import net.frostytrix.fletcherstrestle.fluid.ModFluidTypes;
import net.frostytrix.fletcherstrestle.fluid.PotionFluid;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.neoforge.storage.NeoForgeFluids;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Map;
import java.util.Set;

/** The mod's client entry point on NeoForge: NeoForge's client events, handed to {@link ModClient}. */
@Mod(value = FletcherTrestle.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = FletcherTrestle.MOD_ID, value = Dist.CLIENT)
public class FletcherTrestleNeoForgeClient {
    public FletcherTrestleNeoForgeClient(ModContainer container) {
        // The Mods screen's config button edits the mod's configs.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ModClient.itemProperties(ItemProperties::register));
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ModClient.renderers(new ModClient.RendererSink() {
            @Override
            public <T extends Entity> void entity(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
                event.registerEntityRenderer(type, provider);
            }

            @Override
            public <T extends BlockEntity> void blockEntity(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider) {
                event.registerBlockEntityRenderer(type, provider);
            }
        });
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        ModClient.layerDefinitions(event::registerLayerDefinition);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model model : event.getSkins()) {
            if (event.getSkin(model) instanceof PlayerRenderer renderer) {
                ModClient.playerLayers(renderer, event.getContext().getItemRenderer());
            }
        }
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        ModClient.screens(new ModClient.ScreenSink() {
            @Override
            public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
                    MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> screen) {
                event.register(type, screen);
            }
        });
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ClientKeybinds.all().forEach(event::register);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        // Quiver HUD, drawn above the hotbar.
        event.registerAbove(VanillaGuiLayers.HOTBAR, FletcherTrestle.id("quiver_hud"), QuiverHudOverlay::render);
        // Hearts over mobs for the showcase videos: draws nothing unless the dev-only director asks.
        event.registerAboveAll(ShowcaseHealth.LAYER, ShowcaseHealth::render);
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        ModClient.itemColors(event::register);
    }

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        ModClient.blockColors(event::register);
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        ModClient.clientTick();
    }

    @SubscribeEvent
    public static void renderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            ModClient.afterTranslucentBlocks();
        }
    }

    @SubscribeEvent
    public static void afterFrame(RenderFrameEvent.Post event) {
        ModClient.afterFrame();
    }

    @SubscribeEvent
    public static void guiLayer(RenderGuiLayerEvent.Pre event) {
        if (ModClient.hidesGuiLayer(event.getName())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void mouseScroll(InputEvent.MouseScrollingEvent event) {
        if (ModClient.mouseScrolled(event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void movementInput(MovementInputUpdateEvent event) {
        ModClient.movementInput(event.getEntity(), event.getInput());
    }

    @SubscribeEvent
    public static void fieldOfView(ComputeFovModifierEvent event) {
        event.setNewFovModifier(ModClient.fieldOfView(event.getPlayer(), event.getFovModifier(), event.getNewFovModifier()));
    }

    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(FletcherTrestle.id("modular_loader"), ModularModelLoader.INSTANCE);
    }

    // The emplacement's swivel yoke and cradle turn with its aim, so its renderer
    // draws them; they have to be baked on their own to be found there.
    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        ModClient.standaloneModels(id -> event.register(ModelResourceLocation.standalone(id)));
    }

    private static final ResourceLocation ARROW_SLIT_ID = FletcherTrestle.id("arrow_slit");
    private static final Set<ResourceLocation> QUIVER_IDS = Set.of(
            FletcherTrestle.id("leather_quiver"), FletcherTrestle.id("iron_quiver"),
            FletcherTrestle.id("diamond_quiver"), FletcherTrestle.id("netherite_quiver"));

    // Wrap every baked arrow_slit variant with the dynamic disguise model, and
    // the quivers with the model that draws their selected arrow.
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (var entry : models.entrySet()) {
            if (entry.getKey().id().equals(ARROW_SLIT_ID)) {
                entry.setValue(new ArrowSlitBakedModel(entry.getValue()));
            } else if (QUIVER_IDS.contains(entry.getKey().id())
                    && ModelResourceLocation.INVENTORY_VARIANT.equals(entry.getKey().variant())) {
                entry.setValue(new QuiverBakedModel(entry.getValue()));
            }
        }
    }

    @SubscribeEvent
    public static void onClientExtensions(RegisterClientExtensionsEvent event) {
        // The antler item is drawn from the deer's own antler model.
        event.registerItem(new IClientItemExtensions() {
            private AntlerItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new AntlerItemRenderer();
                }
                return renderer;
            }
        }, ModItems.ANTLER.get());

        // A picked-up warden statue is drawn as the warden in its pose.
        event.registerItem(new IClientItemExtensions() {
            private WardenStatueItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new WardenStatueItemRenderer();
                }
                return renderer;
            }
        }, ModItems.WARDEN_STATUE.get());

        // The liquid potion looks like water, tinted the stored potion's colour.
        event.registerFluidType(new IClientFluidTypeExtensions() {
            private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");
            private static final ResourceLocation WATER_FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");

            @Override
            public ResourceLocation getStillTexture() {
                return WATER_STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return WATER_FLOW;
            }

            @Override
            public int getTintColor(FluidStack stack) {
                return PotionFluid.tint(NeoForgeFluids.fromNeo(stack));
            }
        }, ModFluidTypes.LIQUID_POTION_TYPE.get());
    }
}
