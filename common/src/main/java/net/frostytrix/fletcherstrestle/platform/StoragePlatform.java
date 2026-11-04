package net.frostytrix.fletcherstrestle.platform;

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

/** Item and fluid transfer between the mod's blocks and everything else, the loader's way. */
public interface StoragePlatform {
    /**
     * Fills or empties the tank from what the player is holding: buckets, and any mod's fluid
     * containers. True if something moved.
     */
    boolean interactWithTank(Player player, InteractionHand hand, LiquidTank tank);

    /**
     * Whatever takes items on {@code side} of the block at {@code pos} (a chest, a barrel), as a
     * function that inserts a stack and returns what didn't fit; null if nothing is there.
     */
    @Nullable
    UnaryOperator<ItemStack> inserterAt(Level level, BlockPos pos, Direction side);

    /** The Dipping Vat's liquid potion, still ({@code source}) or flowing. */
    FlowingFluid potionFluid(boolean source);
}
