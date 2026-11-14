package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.item.custom.GarrisonOrdersItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** From the Garrison Orders screen when it closes: what the player wrote on the sheet in this hand. */
public record OrdersEditPacket(boolean mainHand, GarrisonOrders orders) implements CustomPacketPayload {

    public static final Type<OrdersEditPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "orders_edit"));

    public static final StreamCodec<FriendlyByteBuf, OrdersEditPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OrdersEditPacket::mainHand,
            GarrisonOrders.STREAM_CODEC, OrdersEditPacket::orders,
            OrdersEditPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OrdersEditPacket packet, PacketContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                GarrisonOrdersItem.write(player, packet.mainHand(), packet.orders());
            }
        });
    }
}
