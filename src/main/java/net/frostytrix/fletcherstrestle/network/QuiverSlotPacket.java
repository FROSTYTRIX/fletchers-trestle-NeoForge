package net.frostytrix.fletcherstrestle.network;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.item.custom.CarriedQuiver;
import net.frostytrix.fletcherstrestle.item.custom.ModularQuiverItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record QuiverSlotPacket(boolean cycleRight) implements CustomPacketPayload {
    public static final Type<QuiverSlotPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "quiver_slot"));

    public static final StreamCodec<FriendlyByteBuf, QuiverSlotPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, QuiverSlotPacket::cycleRight,
            QuiverSlotPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final QuiverSlotPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            CarriedQuiver quiver = CarriedQuiver.first(player);
            if (quiver == null) return;
            ItemStack stack = quiver.stack();
            // Read the max slots (default to 9 if the component is somehow missing)
            int maxSlots = stack.getOrDefault(ModDataComponents.MAX_QUIVER_SLOTS.get(), 9);

            int current = stack.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);

            // Wrap around this quiver's own slot count. A Sorting quiver
            // skips its empty slots, so the scroll only lands on arrows.
            int step = payload.cycleRight() ? 1 : maxSlots - 1;
            int next = (current + step) % maxSlots;
            if (net.frostytrix.fletcherstrestle.enchantment.ModEnchantments.has(stack,
                    net.frostytrix.fletcherstrestle.enchantment.ModEnchantments.SORTING)) {
                var contents = ModularQuiverItem.getQuiverContents(stack);
                for (int tries = 1; tries < maxSlots && next < contents.size() && contents.get(next).isEmpty(); tries++) {
                    next = (next + step) % maxSlots;
                }
            }

            stack.set(ModDataComponents.QUIVER_SELECTED_SLOT.get(), next);
            quiver.changed(player);
        });
    }
}
