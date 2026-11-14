package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.block.ModBlocks;
import net.frostytrix.fletcherstrestle.block.custom.WardenStatueBlock;
import net.frostytrix.fletcherstrestle.block.entity.WardenStatueBlockEntity;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.config.FletcherConfig;
import net.frostytrix.fletcherstrestle.garrison.KnownPlayers;
import net.frostytrix.fletcherstrestle.garrison.WardenTargeting;
import net.frostytrix.fletcherstrestle.network.OrdersScreenPayload;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Garrison Orders: a sheet of names for Bolt Wardens. Use it to write on it;
 * use it on a warden or its statue to give it these orders (the sheet is kept),
 * or sneak to copy the warden's orders onto the sheet. Only a warden's owner and
 * their teammates can do either. See {@link GarrisonOrders}.
 */
public class GarrisonOrdersItem extends Item {

    /** How many names of each kind the tooltip lists before it just counts the rest. */
    private static final int TOOLTIP_NAMES = 6;

    public GarrisonOrdersItem(Properties properties) {
        super(properties);
    }

    public static GarrisonOrders orders(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ORDERS.get(), GarrisonOrders.NONE);
    }

    private static void setOrders(ItemStack stack, GarrisonOrders orders) {
        if (orders.isEmpty()) {
            stack.remove(ModDataComponents.ORDERS.get());
        } else {
            stack.set(ModDataComponents.ORDERS.get(), orders);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            Services.NETWORK.sendToPlayer(serverPlayer, new OrdersScreenPayload(hand == InteractionHand.MAIN_HAND,
                    FletcherConfig.GARRISON_ON_SIGHT_ORDERS.get()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** On a statue: gives it these orders, or with sneak, copies its orders onto the sheet. Any other block: writing. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.WARDEN_STATUE.get())
                || !(level.getBlockEntity(WardenStatueBlock.base(state, pos)) instanceof WardenStatueBlockEntity statue)) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            ItemStack sheet = context.getItemInHand();
            Vec3 at = Vec3.atCenterOf(statue.getBlockPos().above());
            if (player.isSecondaryUseActive()) {
                copy(player, sheet, statue.getOrders(), statue.getOwner(), statue.getOwnerName(), at);
            } else if (give(player, sheet, statue.getOwner(), statue.getOwnerName(), at)) {
                statue.setOrders(orders(sheet));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Tells this player a warden (or statue) has been given the sheet's orders, if
     * they may give them. Server side: the caller hands the warden the orders.
     *
     * @return whether they may
     */
    public static boolean give(ServerPlayer player, ItemStack sheet, @Nullable UUID owner, String ownerName, Vec3 at) {
        if (!mayOrder(player, owner, ownerName)) return false;
        GarrisonOrders orders = orders(sheet);
        String key = orders.isEmpty() ? "message.fletcherstrestle.orders.cleared"
                : orders.shootsOnSight() && !FletcherConfig.GARRISON_ON_SIGHT_ORDERS.get()
                ? "message.fletcherstrestle.orders.given_not_on_sight"
                : "message.fletcherstrestle.orders.given";
        player.displayClientMessage(Component.translatable(key, orders.summary()), true);
        rustle(player, at);
        return true;
    }

    /** Copies a warden's orders onto the sheet, if this player may. A warden with no orders leaves the sheet alone. */
    public static void copy(ServerPlayer player, ItemStack sheet, GarrisonOrders orders, @Nullable UUID owner,
                            String ownerName, Vec3 at) {
        if (!mayOrder(player, owner, ownerName)) return;
        if (orders.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.fletcherstrestle.orders.nothing_to_copy"), true);
            return;
        }
        setOrders(sheet, orders);
        player.displayClientMessage(Component.translatable("message.fletcherstrestle.orders.copied", orders.summary()), true);
        rustle(player, at);
    }

    /** From the sheet's screen: what the player wrote on the sheet in that hand, its names looked up again. */
    public static void write(ServerPlayer player, boolean mainHand, GarrisonOrders written) {
        ItemStack sheet = player.getItemInHand(mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (sheet.getItem() instanceof GarrisonOrdersItem) {
            setOrders(sheet, KnownPlayers.resolve(player.server, written, orders(sheet)));
        }
    }

    private static boolean mayOrder(ServerPlayer player, @Nullable UUID owner, String ownerName) {
        if (WardenTargeting.mayGiveOrders(player.level(), owner, ownerName, player)) return true;
        player.displayClientMessage(ownerName.isEmpty()
                ? Component.translatable("message.fletcherstrestle.orders.not_yours_unnamed")
                : Component.translatable("message.fletcherstrestle.orders.not_yours", ownerName), true);
        return false;
    }

    private static void rustle(ServerPlayer player, Vec3 at) {
        player.level().playSound(null, at.x, at.y, at.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GarrisonOrders orders = orders(stack);
        if (orders.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.fletcherstrestle.orders.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        names(orders, false, "tooltip.fletcherstrestle.orders.friends", ChatFormatting.GREEN, tooltip);
        names(orders, true, "tooltip.fletcherstrestle.orders.foes", ChatFormatting.RED, tooltip);
        tooltip.add(Component.translatable("tooltip.fletcherstrestle.orders.others", Component.translatable(orders.othersOnSight()
                ? "screen.fletcherstrestle.orders.on_sight" : "screen.fletcherstrestle.orders.if_attacked"))
                .withStyle(ChatFormatting.GRAY));
    }

    private static void names(GarrisonOrders orders, boolean foes, String key, ChatFormatting colour, List<Component> tooltip) {
        List<String> names = orders.players().stream().filter(entry -> entry.foe() == foes)
                .map(GarrisonOrders.Entry::name).toList();
        if (names.isEmpty()) return;
        String shown = String.join(", ", names.subList(0, Math.min(names.size(), TOOLTIP_NAMES)));
        Component list = names.size() > TOOLTIP_NAMES
                ? Component.translatable("tooltip.fletcherstrestle.orders.more", shown, names.size() - TOOLTIP_NAMES)
                : Component.literal(shown);
        tooltip.add(Component.translatable(key, list).withStyle(colour));
    }
}
