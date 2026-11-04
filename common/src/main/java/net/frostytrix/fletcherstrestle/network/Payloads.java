package net.frostytrix.fletcherstrestle.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Where {@code ModNetworking} declares the mod's packets; each loader wires them to its own networking. */
public interface Payloads {
    <T extends CustomPacketPayload> void toServer(CustomPacketPayload.Type<T> type,
                                                  StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler);

    <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type,
                                                  StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler);

    @FunctionalInterface
    interface Handler<T> {
        void handle(T payload, PacketContext context);
    }
}
