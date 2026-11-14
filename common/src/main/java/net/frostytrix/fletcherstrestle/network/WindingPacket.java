package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.garrison.WardenWinding;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * From the winding screen: the player started or stopped winding, or closed the
 * screen ({@link #FINISH}) with how far they got. The server checks the numbers
 * against the time the screen was open.
 */
public record WindingPacket(int action, float progress, float overwind, int greats) implements CustomPacketPayload {

    public static final int RELEASE = 0;
    public static final int HOLD = 1;
    public static final int FINISH = 2;

    public static final Type<WindingPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "winding"));

    public static final StreamCodec<FriendlyByteBuf, WindingPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WindingPacket::action,
            ByteBufCodecs.FLOAT, WindingPacket::progress,
            ByteBufCodecs.FLOAT, WindingPacket::overwind,
            ByteBufCodecs.VAR_INT, WindingPacket::greats,
            WindingPacket::new
    );

    public static WindingPacket input(boolean holding) {
        return new WindingPacket(holding ? HOLD : RELEASE, 0.0f, 0.0f, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WindingPacket packet, PacketContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                WardenWinding.receive(player, packet);
            }
        });
    }
}
