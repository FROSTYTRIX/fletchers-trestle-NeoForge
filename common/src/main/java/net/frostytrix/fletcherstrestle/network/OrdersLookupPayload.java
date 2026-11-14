package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.GarrisonOrdersScreen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

/** The answer to an {@link OrdersLookupPacket}: the player's UUID and their name as they spell it, if the server knows them. */
public record OrdersLookupPayload(String asked, Optional<UUID> id, String name) implements CustomPacketPayload {

    public static final Type<OrdersLookupPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "orders_found"));

    public static final StreamCodec<FriendlyByteBuf, OrdersLookupPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(16), OrdersLookupPayload::asked,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), OrdersLookupPayload::id,
            ByteBufCodecs.stringUtf8(16), OrdersLookupPayload::name,
            OrdersLookupPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OrdersLookupPayload payload, PacketContext context) {
        context.enqueueWork(() -> GarrisonOrdersScreen.lookedUp(payload));
    }
}
