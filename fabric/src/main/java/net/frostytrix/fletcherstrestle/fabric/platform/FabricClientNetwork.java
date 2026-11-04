package net.frostytrix.fletcherstrestle.fabric.platform;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.frostytrix.fletcherstrestle.network.Payloads;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The client half of {@link FabricNetwork}: kept apart so a dedicated server never loads it. */
public final class FabricClientNetwork {
    private FabricClientNetwork() {
    }

    static void send(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    /** Called from the client entry point. */
    public static void init() {
        FabricNetwork.ClientReceivers receivers = new FabricNetwork.ClientReceivers() {
            @Override
            public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, Payloads.Handler<T> handler) {
                ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                        handler.handle(payload, FabricNetwork.context(context.player(), context.client()::execute)));
            }
        };
        FabricNetwork.CLIENT_RECEIVERS.forEach(register -> register.accept(receivers));
    }
}
