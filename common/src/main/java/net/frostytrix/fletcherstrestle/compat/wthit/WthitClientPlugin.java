package net.frostytrix.fletcherstrestle.compat.wthit;

import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IEntityAccessor;
import mcp.mobius.waila.api.IEntityComponentProvider;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import net.frostytrix.fletcherstrestle.block.custom.SteamBoxBlock;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.SteamBoxBlockEntity;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.frostytrix.fletcherstrestle.item.custom.WardenStatueItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * WTHIT client-side plugin: renders the Steam Box's status line from the data
 * sent by {@link WthitCommonPlugin}, a Bolt Warden's spring and owner, and what
 * a warden statue is made of (both already on the client). Referenced from
 * {@code waila_plugins.json}.
 */
public class WthitClientPlugin implements IWailaClientPlugin, IBlockComponentProvider {

    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(this, SteamBoxBlock.class);
        registrar.body(WARDEN, GarrisonGolemEntity.class);
        registrar.body(STATUE, WardenStatueBlock.class);
    }

    private static final IEntityComponentProvider WARDEN = new IEntityComponentProvider() {
        @Override
        public void appendBody(ITooltip tooltip, IEntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof GarrisonGolemEntity golem) {
                golem.statusLines().forEach(tooltip::addLine);
            }
        }
    };

    private static final IBlockComponentProvider STATUE = new IBlockComponentProvider() {
        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            if (accessor.getWorld().getBlockEntity(WardenStatueBlock.base(accessor.getBlockState(), accessor.getPosition()))
                    instanceof WardenStatueBlockEntity statue) {
                List<Component> lines = new ArrayList<>();
                WardenStatueItem.describe(statue.data(), statue.getOrders(), lines);
                lines.forEach(tooltip::addLine);
            }
        }
    };

    @Override
    public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getData().raw();
        if (!data.contains("ft_busy")) return;
        tooltip.addLine(SteamBoxBlockEntity.statusLine(
                data.getBoolean("ft_busy"),
                data.getBoolean("ft_heat"),
                data.getBoolean("ft_water"),
                data.getInt("ft_progress")));
    }
}
