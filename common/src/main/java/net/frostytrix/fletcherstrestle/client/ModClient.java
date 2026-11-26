package net.frostytrix.fletcherstrestle.client;

import net.frostytrix.fletcherstrestle.attachment.ModCrossbowAttachments;
import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.entity.ModBlockEntities;
import net.frostytrix.fletcherstrestle.block.entity.renderer.AntlerRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.DippingVatRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.EmplacementRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.WardenStatueRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.NailRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.RangePostRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.ShavingHorseRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.SteamBoxRenderer;
import net.frostytrix.fletcherstrestle.block.entity.renderer.WeaponRackRenderer;
import net.frostytrix.fletcherstrestle.client.model.TintIndices;
import net.frostytrix.fletcherstrestle.client.render.BowBackLayer;
import net.frostytrix.fletcherstrestle.client.render.QuiverBackLayer;
import net.frostytrix.fletcherstrestle.client.renderer.ModularArrowRenderer;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.entity.ModEntities;
import net.frostytrix.fletcherstrestle.entity.client.AntlerItemModel;
import net.frostytrix.fletcherstrestle.entity.client.BlackHoleRenderer;
import net.frostytrix.fletcherstrestle.entity.client.DeerModel;
import net.frostytrix.fletcherstrestle.entity.client.DeerRenderer;
import net.frostytrix.fletcherstrestle.entity.client.EagleModel;
import net.frostytrix.fletcherstrestle.entity.client.EagleRenderer;
import net.frostytrix.fletcherstrestle.entity.client.GarrisonGolemModel;
import net.frostytrix.fletcherstrestle.entity.client.GarrisonGolemRenderer;
import net.frostytrix.fletcherstrestle.entity.client.HeavyDummyModel;
import net.frostytrix.fletcherstrestle.entity.client.HeavyDummyRenderer;
import net.frostytrix.fletcherstrestle.entity.client.PheasantModel;
import net.frostytrix.fletcherstrestle.entity.client.PheasantRenderer;
import net.frostytrix.fletcherstrestle.item.ModItems;
import net.frostytrix.fletcherstrestle.item.custom.ModularBowItem;
import net.frostytrix.fletcherstrestle.item.custom.ModularCrossbowItem;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.frostytrix.fletcherstrestle.menu.ArcheryTargetScreen;
import net.frostytrix.fletcherstrestle.menu.CrossbowBenchScreen;
import net.frostytrix.fletcherstrestle.menu.FletchingScreen;
import net.frostytrix.fletcherstrestle.menu.ModMenuTypes;
import net.frostytrix.fletcherstrestle.menu.QuiverScreen;
import net.frostytrix.fletcherstrestle.network.QuiverSlotPacket;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.ItemLike;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** The mod's client side, the same on both loaders. Each loader's client entry point registers these. */
public final class ModClient {
    private ModClient() {
    }

    public interface RendererSink {
        <T extends Entity> void entity(EntityType<? extends T> type, EntityRendererProvider<T> provider);

        <T extends BlockEntity> void blockEntity(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider);
    }

    public static void renderers(RendererSink sink) {
        sink.blockEntity(ModBlockEntities.SHAVING_HORSE_BE.get(), ShavingHorseRenderer::new);
        sink.entity(ModEntities.MODULAR_ARROW.get(), ModularArrowRenderer::new);
        sink.blockEntity(ModBlockEntities.DIPPING_VAT_BE.get(), DippingVatRenderer::new);
        sink.blockEntity(ModBlockEntities.STEAM_BOX_BE.get(), SteamBoxRenderer::new);
        sink.entity(ModEntities.EAGLE.get(), EagleRenderer::new);
        sink.blockEntity(ModBlockEntities.WEAPON_RACK_BE.get(), WeaponRackRenderer::new);
        sink.blockEntity(ModBlockEntities.RANGE_POST_BE.get(), RangePostRenderer::new);
        sink.blockEntity(ModBlockEntities.ANTLER_BE.get(), AntlerRenderer::new);
        sink.blockEntity(ModBlockEntities.NAIL_BE.get(), NailRenderer::new);
        sink.blockEntity(ModBlockEntities.EMPLACEMENT_BE.get(), EmplacementRenderer::new);
        sink.blockEntity(ModBlockEntities.WARDEN_STATUE_BE.get(), WardenStatueRenderer::new);
        sink.entity(ModEntities.GARRISON_GOLEM.get(), GarrisonGolemRenderer::new);
        sink.entity(ModEntities.DEER.get(), DeerRenderer::new);
        sink.entity(ModEntities.PHEASANT.get(), PheasantRenderer::new);
        sink.entity(ModEntities.HEAVY_DUMMY.get(), HeavyDummyRenderer::new);
        sink.entity(ModEntities.BLACK_HOLE.get(), BlackHoleRenderer::new);
    }

    public static void layerDefinitions(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> sink) {
        sink.accept(EagleModel.LAYER_LOCATION, EagleModel::createBodyLayer);
        sink.accept(GarrisonGolemModel.LAYER_LOCATION, GarrisonGolemModel::createBodyLayer);
        sink.accept(DeerModel.LAYER_LOCATION, DeerModel::createBodyLayer);
        sink.accept(PheasantModel.LAYER_LOCATION, PheasantModel::createBodyLayer);
        sink.accept(AntlerItemModel.LAYER_LOCATION, AntlerItemModel::createLayer);
        sink.accept(HeavyDummyModel.LAYER_LOCATION, HeavyDummyModel::createBodyLayer);
    }

    /** The quiver and a slung bow on every player's back, both arm models. */
    public static void playerLayers(PlayerRenderer renderer, ItemRenderer itemRenderer) {
        renderer.addLayer(new BowBackLayer(renderer, itemRenderer));
        renderer.addLayer(new QuiverBackLayer(renderer, itemRenderer));
    }

    /** The two parts of the emplacement drawn by its renderer, baked on their own. */
    public static void standaloneModels(java.util.function.Consumer<ResourceLocation> sink) {
        sink.accept(EmplacementRenderer.YOKE);
        sink.accept(EmplacementRenderer.CRADLE);
    }

    public interface ScreenSink {
        <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
                MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> screen);
    }

    public static void screens(ScreenSink sink) {
        sink.register(ModMenuTypes.FLETCHING_MENU.get(), FletchingScreen::new);
        sink.register(ModMenuTypes.QUIVER_MENU.get(), QuiverScreen::new);
        sink.register(ModMenuTypes.ARCHERY_TARGET_MENU.get(), ArcheryTargetScreen::new);
        sink.register(ModMenuTypes.CROSSBOW_BENCH_MENU.get(), CrossbowBenchScreen::new);
    }

    @FunctionalInterface
    public interface ItemPropertySink {
        void register(Item item, ResourceLocation name, ClampedItemPropertyFunction property);
    }

    /** The bow and crossbow model properties, driven by each weapon's own draw time. */
    public static void itemProperties(ItemPropertySink sink) {

            // "pull" animation driven by our per-limb draw time, not vanilla's 20 ticks.
            sink.register(ModItems.MODULAR_BOW.get(), ResourceLocation.withDefaultNamespace("pull"),
                    (stack, level, entity, seed) -> {
                        if (entity == null) {
                            return 0.0F;
                        } else {
                            ModularBowItem bow = (ModularBowItem) stack.getItem();
                            return entity.getUseItem() != stack ? 0.0F :
                                    (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / bow.getDrawTime(stack);
                        }
                    });

            sink.register(ModItems.MODULAR_BOW.get(), ResourceLocation.withDefaultNamespace("pulling"),
                    (stack, level, entity, seed) -> {
                        return entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F;
                    });

            sink.register(ModItems.MODULAR_CROSSBOW.get(), ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) -> {
                if (entity == null || CrossbowItem.isCharged(stack)) {
                    return 0.0F;
                }
                // Divide by the crossbow's OWN charge duration (which a magazine
                // stretches), so the pull animation matches the real draw time.
                float required = stack.getItem() instanceof ModularCrossbowItem crossbow
                        ? Math.max(1, crossbow.requiredChargeTicks(stack, entity))
                        : CrossbowItem.getChargeDuration(stack, entity);
                return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / required;
            });

            sink.register(ModItems.MODULAR_CROSSBOW.get(), ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) -> {
                return entity != null && entity.isUsingItem() && entity.getUseItem() == stack && !CrossbowItem.isCharged(stack) ? 1.0F : 0.0F;
            });

            sink.register(ModItems.MODULAR_CROSSBOW.get(), ResourceLocation.withDefaultNamespace("charged"), (stack, level, entity, seed) -> {
                return entity != null && CrossbowItem.isCharged(stack) ? 1.0F : 0.0F;
            });

            sink.register(ModItems.MODULAR_CROSSBOW.get(), ResourceLocation.withDefaultNamespace("firework"), (stack, level, entity, seed) -> {
                if (entity != null && CrossbowItem.isCharged(stack)) {
                    ChargedProjectiles projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
                    if (projectiles != null && projectiles.contains(Items.FIREWORK_ROCKET)) {
                        return 1.0F;
                    }
                }
                return 0.0F;
            });
    }

    @FunctionalInterface
    public interface ItemColorSink {
        void register(ItemColor color, ItemLike... items);
    }

    @FunctionalInterface
    public interface BlockColorSink {
        void register(BlockColor color, Block... blocks);
    }

    // Tints layer 3 of the modular arrow item model (the liquid overlay
    // added by ModularBakedModel) with the potion's color. Layers 0-2 are
    // the shaft / fletching / head: untouched.
    public static void itemColors(ItemColorSink sink) {
        sink.register((stack, tintIndex) -> {
            if (tintIndex != TintIndices.ARROW_LIQUID) return 0xFFFFFFFF;
            net.minecraft.world.item.alchemy.PotionContents pc =
                    stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
            if (pc == null) return 0xFFFFFFFF;
            // PotionContents.getColor() returns RGB; combine with full alpha.
            return 0xFF000000 | (pc.getColor() & 0xFFFFFF);
        }, ModItems.MODULAR_ARROW.get());

        // A dyed quiver's leather takes the dye. The arrow drawn in a quiver keeps
        // its own colours: a tipped arrow's potion, a dipped glass vial.
        sink.register((stack, tintIndex) -> {
            if (tintIndex == TintIndices.QUIVER_DYE) {
                return DyedItemColor.getOrDefault(stack, 0xFFFFFFFF);
            }
            ItemStack arrow = ModularQuiverItem.selectedArrows(stack);
            // Read when drawn: NeoForge hands out colours before Minecraft keeps its own table.
            return arrow.isEmpty() ? 0xFFFFFFFF : Minecraft.getInstance().itemColors.getColor(arrow, tintIndex);
        }, ModItems.LEATHER_QUIVER.get(), ModItems.IRON_QUIVER.get(),
                ModItems.DIAMOND_QUIVER.get(), ModItems.NETHERITE_QUIVER.get());

        // Hunting garb's first layer takes the dye, brown when undyed as leather is.
        sink.register((stack, tintIndex) -> tintIndex == 0 ? DyedItemColor.getOrDefault(stack, DyedItemColor.LEATHER_COLOR) : 0xFFFFFFFF,
                ModItems.HUNTERS_HOOD.get(), ModItems.HUNTERS_CLOAK.get());

        // A dyed bow's grip wrap takes the dye; no other layer of a bow is tinted.
        sink.register((stack, tintIndex) ->
                        tintIndex == TintIndices.BOW_GRIP_LAYER
                                && stack.has(net.minecraft.core.component.DataComponents.DYED_COLOR)
                                ? DyedItemColor.getOrDefault(stack, 0xFFFFFFFF) : 0xFFFFFFFF,
                ModItems.MODULAR_BOW.get());
    }

    public static void blockColors(BlockColorSink sink) {
        sink.register((state, level, pos, tintIndex) -> {
            if (tintIndex == 0 && level != null && pos != null) {
                return BiomeColors.getAverageWaterColor(level, pos);
            }

            return 0x3F76E4;

        }, ModBlocks.STEAM_BOX.get());

        // Arrow slit: delegate tinting to whatever block it's disguised as, so
        // grass/leaves/etc. get their proper biome colour.
        sink.register((state, level, pos, tintIndex) -> {
            if (level != null && pos != null
                    && level.getBlockEntity(pos) instanceof net.frostytrix.fletcherstrestle.block.entity.ArrowSlitBlockEntity slit
                    && slit.hasMimic()) {
                return Minecraft.getInstance().getBlockColors().getColor(slit.getMimic(), level, pos, tintIndex);
            }
            return -1;
        }, ModBlocks.ARROW_SLIT.get());
    }

    /** Once a frame, after the world's translucent blocks: things a shader pack must not fog are drawn here. */
    public static void afterTranslucentBlocks() {
        net.frostytrix.fletcherstrestle.entity.client.BlackHoleRenderer.drawHeldBack();
        ShowcaseHealth.captureView(Minecraft.getInstance());
    }

    /** Once a frame, once everything (HUD included) is drawn. */
    public static void afterFrame() {
        ShowcaseRecorder.onFrameDrawn();
    }

    /** Whether to skip drawing a HUD layer this frame (the showcase videos hide most of them). */
    public static boolean hidesGuiLayer(ResourceLocation layer) {
        return ShowcaseDirector.hidesLayer(layer);
    }

    /** At the end of every client tick. */
    public static void clientTick() {
        ShowcaseDirector.onClientTick();

        // Horse Logic
        ClientState.isFreeLooking = ClientKeybinds.FREE_LOOK_KEY.isDown();

        while (ClientKeybinds.GALLOP_LOCK_KEY.consumeClick()) {
            ClientState.isGallopLocked = !ClientState.isGallopLocked;
        }

        net.frostytrix.fletcherstrestle.client.DrawReadyCue.tick();

        //Quiver Logic
        if (ClientKeybinds.QUIVER_MODIFIER.isDown()) {
            QuiverHudOverlay.displayTicks = Math.max(QuiverHudOverlay.displayTicks, 10);
        }

        QuiverHudOverlay.slideProgressO = QuiverHudOverlay.slideProgress;

        if (QuiverHudOverlay.displayTicks > 0) {
            QuiverHudOverlay.displayTicks--;
            if (QuiverHudOverlay.slideProgress < 10.0f) {
                QuiverHudOverlay.slideProgress += 1.5f;
            }
        } else {
            if (QuiverHudOverlay.slideProgress > 0.0f) {
                QuiverHudOverlay.slideProgress -= 1.0f;
            }
        }
        QuiverHudOverlay.slideProgress = Mth.clamp(QuiverHudOverlay.slideProgress, 0.0f, 10.0f);

        ClientState.isFreeLooking = ClientKeybinds.FREE_LOOK_KEY.isDown();

        // Save the old animation state for the smooth lerp
        QuiverHudOverlay.slideProgressO = QuiverHudOverlay.slideProgress;

        // Process the timer and animation states
        if (QuiverHudOverlay.displayTicks > 0) {
            QuiverHudOverlay.displayTicks--;
            // If the timer is active, slide IN (up to a max of 10)
            if (QuiverHudOverlay.slideProgress < 10) {
                QuiverHudOverlay.slideProgress++;
            }
        } else {
            // If the timer is dead, slide OUT (down to 0)
            if (QuiverHudOverlay.slideProgress > 0) {
                QuiverHudOverlay.slideProgress--;
            }
        }

        // Handle Keybinds
        while (ClientKeybinds.CYCLE_LEFT.consumeClick()) {
            Services.NETWORK.sendToServer(new QuiverSlotPacket(false));
            // Only resets the timer, so the slide-in doesn't replay while it's already open.
            QuiverHudOverlay.displayTicks = 60;
        }

        while (ClientKeybinds.CYCLE_RIGHT.consumeClick()) {
            Services.NETWORK.sendToServer(new QuiverSlotPacket(true));
            QuiverHudOverlay.displayTicks = 60;
        }

        while (ClientKeybinds.SCOPE_TOGGLE.consumeClick()) {
            ClientState.scopeActive = !ClientState.scopeActive;
        }

        while (ClientKeybinds.OPEN_SKILLS.consumeClick()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen == null && mc.player != null && ClientArcheryData.loaded) {
                mc.setScreen(new ArcherySkillScreen());
            }
        }
    
    }

    /** The mouse wheel turned by {@code deltaY}: true if the mod used it (the hotbar shouldn't scroll). */
    public static boolean mouseScrolled(double deltaY) {
        boolean cancel = false;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null) return false;

        // Check if our modifier key is actively being held down
        if (ClientKeybinds.QUIVER_MODIFIER.isDown()) {

            // Verify the player actually carries a quiver
            boolean hasQuiver = net.frostytrix.fletcherstrestle.item.custom.CarriedQuiver.first(player) != null;

            if (hasQuiver) {
                // CANCEL the vanilla event so the hotbar stops scrolling
                cancel = true;

                // Scroll direction, sent to the server.
                double delta = deltaY;
                if (delta != 0) {
                    // Scroll down cycles right, scroll up cycles left.
                    boolean cycleRight = delta < 0;
                    Services.NETWORK.sendToServer(new QuiverSlotPacket(cycleRight));
                    // Pop the Quiver HUD open so the change is visible.
                    QuiverHudOverlay.displayTicks = 60; // 3 seconds
                }
            }
        }
        return cancel;
    }

    /** The player's movement keys this tick, which the mod may change (cruise control on a horse). */
    public static void movementInput(Player player, Input input) {
        

        // Auto-disable if the player dismounts.
        if (!player.isPassenger() && ClientState.isGallopLocked) {
            ClientState.isGallopLocked = false;
        }

        // Cruise control: hold the mount moving forward.
        if (ClientState.isGallopLocked && player.getVehicle() instanceof AbstractHorse) {
            input.up = true;
            input.forwardImpulse = 1.0F;

            // Pressing 'S' (brake) cancels cruise control.
            if (input.down) {
                ClientState.isGallopLocked = false;
            }
        }
        

        if (player.isUsingItem() && player.getUseItem().getItem() == ModItems.MODULAR_BOW.get()) {

            var assembly = player.getUseItem().get(ModDataComponents.BOW_ASSEMBLY.get());

            if (assembly != null && assembly.limbMaterial().equals("Jungle")) {

                input.forwardImpulse *= 5.0F;
                input.leftImpulse *= 5.0F;
            }
        }
    
    }

    /** FOV multiplier from a fitted scope (optic) attachment, or 1.0 if none. */
    private static float scopeZoomFor(Player player, ItemStack stack) {
        ResourceLocation attId = stack.get(ModDataComponents.CROSSBOW_ATTACHMENT.get());
        if (attId == null) {
            return 1.0F;
        }
        var registry = player.level().registryAccess()
                .registryOrThrow(ModCrossbowAttachments.CROSSBOW_ATTACHMENT);
        var def = registry.get(attId);
        return def != null ? def.stats().zoom() : 1.0F;
    }

    /**
     * The field of view multiplier: drawing a bow or crossbow and a fitted scope zoom in.
     * {@code fovModifier} is vanilla's before the FOV effects setting scales it, {@code fov} after;
     * returns the one to use. The draw zooms follow the FOV effects setting, like vanilla's bow;
     * the scope, like the spyglass, doesn't.
     */
    public static float fieldOfView(Player player, float fovModifier, float fov) {
        ItemStack stack = player.getUseItem();
        float effects = Minecraft.getInstance().options.fovEffectScale().get().floatValue();

        if (player.isUsingItem() && stack.getItem() instanceof ModularCrossbowItem crossbow) {
            float f = (float) (stack.getUseDuration(player) - player.getUseItemRemainingTicks());
            float maxDrawTime = crossbow.getUseDuration(stack, player) - 3;
            float progress = f / maxDrawTime;

            if (progress > 1.0F) {
                progress = 1.0F;
            } else {
                progress = progress * progress;
            }

            // Standard vanilla zoom (up to 15%) while charging.
            fov = Mth.lerp(effects, 1.0F, fovModifier * (1.0F - (progress * 0.15F)));
        }

        // Scope ADS: a loaded crossbow with a scope fitted zooms while the
        // scope toggle (keybind) is on. This is the "aim to shoot" zoom.
        ItemStack held = player.getMainHandItem();
        if (ClientState.scopeActive
                && held.getItem() instanceof ModularCrossbowItem
                && net.minecraft.world.item.CrossbowItem.isCharged(held)) {
            float scopeZoom = scopeZoomFor(player, held);
            // Dead Calm: a settled archer's scope reaches one step further.
            if (scopeZoom < 1.0F && net.frostytrix.fletcherstrestle.progression.DeadCalm.isCalm(player)) {
                scopeZoom *= 0.75F;
            }
            if (scopeZoom < 1.0F) {
                fov = (fovModifier * scopeZoom);
            }
        }

        if (player.isUsingItem() && stack.getItem() instanceof ModularBowItem bow) {
            int ticksUsed = stack.getUseDuration(player) - player.getUseItemRemainingTicks();

            float drawTime = bow.getDrawTime(stack);

            float progress = (float) ticksUsed / drawTime;
            if (progress > 1.0F) {
                progress = 1.0F;
            } else {
                progress = progress * progress;
            }

            fov = Mth.lerp(effects, 1.0F, fovModifier * (1.0F - (progress * 0.15F)));
        }
        return fov;
    }
}
