package net.frostytrix.fletcherstrestle.network;

import com.mojang.authlib.GameProfile;
import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.garrison.KnownPlayers;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** From the Garrison Orders screen: has a player by this name been on the server? */
public record OrdersLookupPacket(String name) implements CustomPacketPayload {

    public static final Type<OrdersLookupPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "orders_lookup"));

    public static final StreamCodec<FriendlyByteBuf, OrdersLookupPacket> CODEC =
            ByteBufCodecs.stringUtf8(16).map(OrdersLookupPacket::new, OrdersLookupPacket::name).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OrdersLookupPacket packet, PacketContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            GameProfile profile = KnownPlayers.byName(player.server, packet.name());
            Services.NETWORK.sendToPlayer(player, profile != null
                    ? new OrdersLookupPayload(packet.name(), Optional.of(profile.getId()), profile.getName())
                    : new OrdersLookupPayload(packet.name(), Optional.empty(), packet.name()));
        });
    }
}
