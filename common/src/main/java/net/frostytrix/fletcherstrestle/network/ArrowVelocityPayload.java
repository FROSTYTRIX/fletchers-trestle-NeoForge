package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.entity.custom.ModularArrowEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> client, right after a modular arrow appears for a player: its true velocity, which the
 * spawn packet clamps. NeoForge sends this with the spawn packet itself, so only Fabric uses it.
 */
public record ArrowVelocityPayload(int entityId, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<ArrowVelocityPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "arrow_velocity"));

    public static final StreamCodec<FriendlyByteBuf, ArrowVelocityPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ArrowVelocityPayload::entityId,
            ByteBufCodecs.DOUBLE, ArrowVelocityPayload::x,
            ByteBufCodecs.DOUBLE, ArrowVelocityPayload::y,
            ByteBufCodecs.DOUBLE, ArrowVelocityPayload::z,
            ArrowVelocityPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final ArrowVelocityPayload payload, final PacketContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getEntity(payload.entityId()) instanceof ModularArrowEntity arrow) {
                arrow.setDeltaMovement(payload.x(), payload.y(), payload.z());
            }
        });
    }
}
