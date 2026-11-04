package net.frostytrix.fletcherstrestle.neoforge.platform;

import net.frostytrix.fletcherstrestle.fluid.ModFluidTypes;
import net.frostytrix.fletcherstrestle.fluid.ModFluids;
import net.frostytrix.fletcherstrestle.neoforge.storage.TankHandler;
import net.frostytrix.fletcherstrestle.platform.StoragePlatform;
import net.frostytrix.fletcherstrestle.storage.LiquidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;

public class NeoForgeStorage implements StoragePlatform {
    // Links the fluid type to the still and flowing liquid potion. NeoForge needs a flowing
    // fluid even though this one never flows.
    private static final BaseFlowingFluid.Properties LIQUID_POTION = new BaseFlowingFluid.Properties(
            ModFluidTypes.LIQUID_POTION_TYPE, ModFluids.LIQUID_POTION_SOURCE, ModFluids.LIQUID_POTION_FLOWING);

    @Override
    public boolean interactWithTank(Player player, InteractionHand hand, LiquidTank tank) {
        return FluidUtil.interactWithFluidHandler(player, hand, new TankHandler(tank));
    }

    @Override
    @Nullable
    public UnaryOperator<ItemStack> inserterAt(Level level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler == null ? null : stack -> ItemHandlerHelper.insertItemStacked(handler, stack, false);
    }

    @Override
    public FlowingFluid potionFluid(boolean source) {
        return source ? new BaseFlowingFluid.Source(LIQUID_POTION) : new BaseFlowingFluid.Flowing(LIQUID_POTION);
    }
}
