package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.component.WardenData;
import net.frostytrix.fletcherstrestle.entity.custom.GarrisonGolemEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Locale;

/**
 * A Bolt Warden statue picked up: it keeps the warden (wood, health, owner, name
 * and orders), and its tooltip says what it's made of, who it serves, how cracked
 * it is and what its orders are.
 */
public class WardenStatueItem extends BlockItem {

    public WardenStatueItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        describe(stack.getOrDefault(ModDataComponents.WARDEN.get(), WardenData.DEFAULT),
                stack.getOrDefault(ModDataComponents.ORDERS.get(), GarrisonOrders.NONE), tooltip);
    }

    /** What a statue is made of, who it serves, how cracked it is and its orders: for its item, and Jade or WTHIT. */
    public static void describe(WardenData data, GarrisonOrders orders, List<Component> tooltip) {
        Block logs = data.logs().map(BuiltInRegistries.BLOCK::get).orElse(GarrisonGolemEntity.WOODS.get(data.wood()));
        if (logs != null) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.warden_statue.wood", logs.getName())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (!data.ownerName().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.warden_statue.owner", data.ownerName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (data.owner().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.warden_statue.unclaimed")
                    .withStyle(ChatFormatting.GRAY));
        }
        Crackiness.Level cracks = Crackiness.GOLEM.byFraction(data.health() / WardenData.MAX_HEALTH);
        if (cracks != Crackiness.Level.NONE) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.warden_statue.cracks."
                    + cracks.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        }
        if (!orders.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.warden.orders", orders.summary())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
