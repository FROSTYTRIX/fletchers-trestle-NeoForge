package net.frostytrix.fletcherstrestle.compat.jade;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.custom.SteamBoxBlock;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.SteamBoxBlockEntity;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.item.custom.WardenStatueItem;
import net.frostytrix.fletcherstrestle.client.ShowcaseDirector;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Jade integration. The water tank and inventory already show via Jade's
 * built-in capability providers; this adds the Steam Box's heat/steaming status,
 * a Bolt Warden's spring and owner, and what a warden statue is made of.
 */
@WailaPlugin
public class FletcherJadePlugin implements IWailaPlugin {

    private static final ResourceLocation STEAM_BOX =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "steam_box");
    private static final ResourceLocation WARDEN =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "warden");
    private static final ResourceLocation WARDEN_STATUE =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "warden_statue");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(SteamBoxProvider.INSTANCE, SteamBoxBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SteamBoxProvider.INSTANCE, SteamBoxBlock.class);
        registration.registerEntityComponent(WardenProvider.INSTANCE, GarrisonGolemEntity.class);
        registration.registerBlockComponent(StatueProvider.INSTANCE, WardenStatueBlock.class);
        // The showcase director's trimmed HUD hides the tooltip too (development only).
        registration.addBeforeRenderCallback((box, rect, graphics, accessor) -> ShowcaseDirector.hidesOverlays());
    }

    /** Everything it needs is already on the client: the warden syncs it. */
    enum WardenProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof GarrisonGolemEntity golem) {
                golem.statusLines().forEach(tooltip::add);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return WARDEN;
        }
    }

    /** The statue's block entity sends the client everything this shows. */
    enum StatueProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getLevel().getBlockEntity(WardenStatueBlock.base(accessor.getBlockState(), accessor.getPosition()))
                    instanceof WardenStatueBlockEntity statue) {
                List<Component> lines = new ArrayList<>();
                WardenStatueItem.describe(statue.data(), statue.getOrders(), lines);
                lines.forEach(tooltip::add);
            }
        }

        @Override
        public ResourceLocation getUid() {
            return WARDEN_STATUE;
        }
    }

    enum SteamBoxProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof SteamBoxBlockEntity box) {
                data.putBoolean("ft_heat", SteamBoxBlockEntity.hasHeatBelow(accessor.getLevel(), accessor.getPosition()));
                data.putBoolean("ft_busy", box.hasCookingItems());
                data.putBoolean("ft_water", box.hasWaterToSteam());
                data.putInt("ft_progress", box.getDisplayProgress());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("ft_busy")) return;
            tooltip.add(SteamBoxBlockEntity.statusLine(
                    data.getBoolean("ft_busy"),
                    data.getBoolean("ft_heat"),
                    data.getBoolean("ft_water"),
                    data.getInt("ft_progress")));
        }

        @Override
        public ResourceLocation getUid() {
            return STEAM_BOX;
        }
    }
}
