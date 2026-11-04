package net.frostytrix.fletcherstrestle.fabric.platform;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.frostytrix.fletcherstrestle.fabric.storage.FabricPotionFluid;
import net.frostytrix.fletcherstrestle.fabric.storage.TankStorage;
import net.frostytrix.fletcherstrestle.platform.StoragePlatform;
import net.frostytrix.fletcherstrestle.storage.LiquidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;

public class FabricStorage implements StoragePlatform {
    @Override
    public boolean interactWithTank(Player player, InteractionHand hand, LiquidTank tank) {
        return FluidStorageUtil.interactWithFluidStorage(new TankStorage(tank), player, hand);
    }

    @Override
    @Nullable
    public UnaryOperator<ItemStack> inserterAt(Level level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) {
            return null;
        }
        return stack -> {
            if (stack.isEmpty()) {
                return stack;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
                return stack.copyWithCount(stack.getCount() - (int) inserted);
            }
        };
    }

    @Override
    public FlowingFluid potionFluid(boolean source) {
        return source ? new FabricPotionFluid.Source() : new FabricPotionFluid.Flowing();
    }
}
