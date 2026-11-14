package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.GarrisonOrdersScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Opens the Garrison Orders in this hand, saying whether the server lets wardens shoot on sight. */
public record OrdersScreenPayload(boolean mainHand, boolean onSightAllowed) implements CustomPacketPayload {

    public static final Type<OrdersScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "orders_screen"));

    public static final StreamCodec<FriendlyByteBuf, OrdersScreenPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, OrdersScreenPayload::mainHand,
            ByteBufCodecs.BOOL, OrdersScreenPayload::onSightAllowed,
            OrdersScreenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OrdersScreenPayload payload, PacketContext context) {
        context.enqueueWork(() -> GarrisonOrdersScreen.open(payload));
    }
}
