package net.frostytrix.fletcherstrestle.fabric.platform;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.frostytrix.fletcherstrestle.network.ModNetworking;
import net.frostytrix.fletcherstrestle.network.PacketContext;
import net.frostytrix.fletcherstrestle.network.Payloads;
import net.frostytrix.fletcherstrestle.platform.NetworkPlatform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class FabricNetwork implements NetworkPlatform {
    /** Client receivers, registered by the client entry point once the payload types exist. */
    static final List<Consumer<ClientReceivers>> CLIENT_RECEIVERS = new ArrayList<>();

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        FabricClientNetwork.send(payload);
    }

    /** Called from the entry point: declares every payload, and the server's receivers. */
    public static void init() {
        ModNetworking.register(new Payloads() {
            @Override
            public <T extends CustomPacketPayload> void toServer(CustomPacketPayload.Type<T> type,
                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler) {
                PayloadTypeRegistry.playC2S().register(type, codec);
                ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                        handler.handle(payload, context(context.player(), context.server()::execute)));
            }

            @Override
            public <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type,
                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Handler<T> handler) {
                PayloadTypeRegistry.playS2C().register(type, codec);
                CLIENT_RECEIVERS.add(receivers -> receivers.register(type, handler));
            }
        });
    }

    static PacketContext context(Player player, Consumer<Runnable> executor) {
        return new PacketContext() {
            @Override
            public Player player() {
                return player;
            }

            @Override
            public void enqueueWork(Runnable work) {
                executor.accept(work);
            }
        };
    }

    interface ClientReceivers {
        <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, Payloads.Handler<T> handler);
    }
}
