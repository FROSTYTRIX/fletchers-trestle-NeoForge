package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.client.WindingScreen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Opens the winding screen for a Bolt Warden (its name, how wound it already is,
 * and whether the server plays it with skill checks), or with {@code open} false,
 * closes it.
 */
public record WindingScreenPayload(boolean open, float spring, boolean minigame, Component name)
        implements CustomPacketPayload {

    public static final Type<WindingScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "winding_screen"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WindingScreenPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WindingScreenPayload::open,
            ByteBufCodecs.FLOAT, WindingScreenPayload::spring,
            ByteBufCodecs.BOOL, WindingScreenPayload::minigame,
            ComponentSerialization.TRUSTED_STREAM_CODEC, WindingScreenPayload::name,
            WindingScreenPayload::new
    );

    public static WindingScreenPayload close() {
        return new WindingScreenPayload(false, 0.0f, false, Component.empty());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WindingScreenPayload payload, PacketContext context) {
        context.enqueueWork(() -> WindingScreen.receive(payload));
    }
}
