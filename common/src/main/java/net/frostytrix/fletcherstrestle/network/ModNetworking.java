package net.frostytrix.fletcherstrestle.network;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The mod's packets. Each loader's networking calls {@link #register} once. */
public class ModNetworking {

    public static void register(final Payloads registrar) {

        // Client → Server : change tab in the fletching menu
        registrar.toServer(
                FletchingTabPayload.TYPE,
                FletchingTabPayload.STREAM_CODEC,
                FletchingTabPayload::handleData
        );

        // Client → Server : change active quiver slot
        registrar.toServer(
                QuiverSlotPacket.TYPE,
                QuiverSlotPacket.CODEC,
                QuiverSlotPacket::handle
        );

        // ----------------------------------

        registrar.toServer(
                TuningPacket.TYPE,
                TuningPacket.CODEC,
                TuningPacket::handle
        );

        // Server → Client : sync shot list to the archery target GUI
        registrar.toClient(
                TargetSyncPacket.TYPE,
                TargetSyncPacket.CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player()))
        );

        registrar.toServer(
                ClearShotsPacket.TYPE,
                ClearShotsPacket.CODEC,
                (payload, context) -> context.enqueueWork(() -> payload.handle(context.player()))
        );

        registrar.toServer(
                MountSyncPayload.TYPE,
                MountSyncPayload.CODEC,
                ModNetworking::handleMountSync
        );

        // Server → Client : sync archery XP + skill ranks
        registrar.toClient(
                ArcherySyncPacket.TYPE,
                ArcherySyncPacket.CODEC,
                ArcherySyncPacket::handle
        );

        // Client → Server : spend a skill point
        registrar.toServer(
                SpendSkillPacket.TYPE,
                SpendSkillPacket.CODEC,
                SpendSkillPacket::handle
        );

        // Server → Client : a Range Post's board
        registrar.toClient(
                RangeBoardPayload.TYPE,
                RangeBoardPayload.CODEC,
                RangeBoardPayload::handle
        );

        // Client → Server : refresh an open board, or enter its round
        registrar.toClient(
                ArrowVelocityPayload.TYPE,
                ArrowVelocityPayload.CODEC,
                ArrowVelocityPayload::handle
        );

        registrar.toServer(
                RangeBoardRequestPacket.TYPE,
                RangeBoardRequestPacket.CODEC,
                RangeBoardRequestPacket::handle
        );
    }

    public static void handleMountSync(final MountSyncPayload payload, final PacketContext context) {
        context.enqueueWork(() -> {
            // Find the player who sent the packet
            Entity sender = context.player();
            if (sender == null || sender.level() == null) return;

            Entity entity = sender.level().getEntity(payload.entityId());

            // Only apply if it's a living mount the sender is actually riding.
            if (entity instanceof LivingEntity mount && mount.hasPassenger(sender)) {
                mount.setYRot(payload.yRot());
                mount.yBodyRot = payload.yRot();
                mount.yHeadRot = payload.yRot();
            }
        });
    }
}