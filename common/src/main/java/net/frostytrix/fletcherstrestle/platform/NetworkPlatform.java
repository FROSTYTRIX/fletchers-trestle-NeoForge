package net.frostytrix.fletcherstrestle.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Sends the mod's packets; {@code ModNetworking} says which there are. */
public interface NetworkPlatform {
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** From the client only. */
    void sendToServer(CustomPacketPayload payload);
}
