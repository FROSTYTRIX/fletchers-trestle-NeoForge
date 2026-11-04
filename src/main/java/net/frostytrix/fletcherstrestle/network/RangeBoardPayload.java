package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.frostytrix.fletcherstrestle.client.RangeBoardScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;

/**
 * Everything a Range Post's board shows, sent to the player looking at it:
 * when they open it ({@code open}), and again each second while it's open.
 */
public record RangeBoardPayload(BlockPos pos, boolean open, List<TargetRow> targets, List<RangePostBlockEntity.Best> best,
                                int max, int record, String recordHolder, boolean fletcher, boolean prizeTaken,
                                int phase, int seconds, List<String> entrants, String shooter, int end, boolean joined,
                                Optional<Card> card) implements CustomPacketPayload {

    public static final Type<RangeBoardPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "range_board"));

    public static final int IDLE = 0, LOBBY = 1, SHOOTING = 2, BETWEEN = 3;

    /** A target near the post: its distance, multiplier, whether it counts, and which ends it's shot in (bits 0-2). */
    public record TargetRow(int distance, int multiplier, int status, int ends) {
        public static final int USED = 0, SPARE = 1, TOO_CLOSE = 2, OFF_LINE = 3, FACING_AWAY = 4;
    }

    /**
     * An archer's round: per end the target's distance and multiplier, then the
     * rings of every arrow in order (0 a miss, -1 not shot yet) and where each one
     * that hit landed on the face, as (end, u, v) triples.
     */
    public record Card(int[] distances, int[] multipliers, int[] rings, float[] marks, int total, int max, int medal,
                       boolean live) {
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<FriendlyByteBuf, RangeBoardPayload> CODEC = StreamCodec.of(
            RangeBoardPayload::write, RangeBoardPayload::read);

    private static void write(FriendlyByteBuf buf, RangeBoardPayload p) {
        buf.writeBlockPos(p.pos);
        buf.writeBoolean(p.open);
        buf.writeCollection(p.targets, (b, t) -> {
            b.writeVarInt(t.distance());
            b.writeVarInt(t.multiplier());
            b.writeVarInt(t.status());
            b.writeVarInt(t.ends());
        });
        buf.writeCollection(p.best, (b, e) -> {
            b.writeUtf(e.name());
            b.writeVarInt(e.score());
            b.writeVarInt(e.medal());
        });
        buf.writeVarInt(p.max);
        buf.writeInt(p.record);
        buf.writeUtf(p.recordHolder);
        buf.writeBoolean(p.fletcher);
        buf.writeBoolean(p.prizeTaken);
        buf.writeVarInt(p.phase);
        buf.writeVarInt(p.seconds);
        buf.writeCollection(p.entrants, FriendlyByteBuf::writeUtf);
        buf.writeUtf(p.shooter);
        buf.writeVarInt(p.end);
        buf.writeBoolean(p.joined);
        buf.writeOptional(p.card, (b, c) -> {
            b.writeVarIntArray(c.distances());
            b.writeVarIntArray(c.multipliers());
            b.writeVarIntArray(c.rings());
            b.writeVarInt(c.marks().length);
            for (float f : c.marks()) {
                b.writeFloat(f);
            }
            b.writeVarInt(c.total());
            b.writeVarInt(c.max());
            b.writeVarInt(c.medal());
            b.writeBoolean(c.live());
        });
    }

    private static RangeBoardPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean open = buf.readBoolean();
        List<TargetRow> targets = buf.readList(b -> new TargetRow(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        List<RangePostBlockEntity.Best> best = buf.readList(b -> new RangePostBlockEntity.Best(b.readUtf(), b.readVarInt(), b.readVarInt()));
        int max = buf.readVarInt();
        int record = buf.readInt();
        String holder = buf.readUtf();
        boolean fletcher = buf.readBoolean();
        boolean prizeTaken = buf.readBoolean();
        int phase = buf.readVarInt();
        int seconds = buf.readVarInt();
        List<String> entrants = buf.readList(FriendlyByteBuf::readUtf);
        String shooter = buf.readUtf();
        int end = buf.readVarInt();
        boolean joined = buf.readBoolean();
        Optional<Card> card = buf.readOptional(b -> {
            int[] distances = b.readVarIntArray();
            int[] multipliers = b.readVarIntArray();
            int[] rings = b.readVarIntArray();
            float[] marks = new float[Math.min(b.readVarInt(), 3 * 64)];
            for (int i = 0; i < marks.length; i++) {
                marks[i] = b.readFloat();
            }
            return new Card(distances, multipliers, rings, marks, b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean());
        });
        return new RangeBoardPayload(pos, open, targets, best, max, record, holder, fletcher, prizeTaken, phase, seconds,
                entrants, shooter, end, joined, card);
    }

    public static void handle(RangeBoardPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> RangeBoardScreen.receive(payload));
    }
}
