package net.frostytrix.fletcherstrestle.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.frostytrix.fletcherstrestle.garrison.WardenStatues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Remembers which player is using an item on a block while the use runs, so a
 * Bolt Warden statue their pumpkin completes knows its builder. NeoForge places
 * the block and only then runs its {@code onPlace}, both inside this method, so
 * the whole of it is wrapped. Without this hook a statue is simply unclaimed
 * until someone winds it.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModePlacerMixin {

    @WrapMethod(method = "useItemOn", require = 0)
    private InteractionResult fletcherstrestle$rememberPlacer(ServerPlayer player, Level level, ItemStack stack,
                                                             InteractionHand hand, BlockHitResult hit,
                                                             Operation<InteractionResult> original) {
        return WardenStatues.asPlacer(player, () -> original.call(player, level, stack, hand, hit));
    }
}
