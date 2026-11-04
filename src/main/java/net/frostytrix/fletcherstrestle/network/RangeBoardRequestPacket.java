package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** From an open Range Post board: send it again, and with {@code enter}, pay an emerald to enter the round first. */
public record RangeBoardRequestPacket(BlockPos pos, boolean enter) implements CustomPacketPayload {

    public static final Type<RangeBoardRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "range_board_request"));

    /** How far from the post a player can be and still use its board. */
    public static final double REACH = 8.0;

    public static final StreamCodec<FriendlyByteBuf, RangeBoardRequestPacket> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RangeBoardRequestPacket::pos,
            ByteBufCodecs.BOOL, RangeBoardRequestPacket::enter,
            RangeBoardRequestPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RangeBoardRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)
                    || player.distanceToSqr(packet.pos().getCenter()) > REACH * REACH
                    || !player.level().isLoaded(packet.pos())
                    || !(player.level().getBlockEntity(packet.pos()) instanceof RangePostBlockEntity post)) {
                return;
            }
            if (packet.enter()) {
                post.enterFromBoard(player);
            }
            PacketDistributor.sendToPlayer(player, post.board(player, false));
        });
    }
}
