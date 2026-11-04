package net.frostytrix.fletcherstrestle.fabric.storage;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.frostytrix.fletcherstrestle.storage.SlottedItems;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** {@link SlottedItems} as a Fabric item storage, for hoppers and pipes. */
public class SlotsStorage extends CombinedStorage<ItemVariant, SlotsStorage.Slot> {
    public SlotsStorage(SlottedItems slots) {
        super(slots(slots));
    }

    private static List<Slot> slots(SlottedItems slots) {
        List<Slot> list = new ArrayList<>();
        for (int i = 0; i < slots.getSlots(); i++) {
            list.add(new Slot(slots, i));
        }
        return list;
    }

    public static class Slot extends SnapshotParticipant<ItemStack> implements SingleSlotStorage<ItemVariant> {
        private final SlottedItems slots;
        private final int slot;

        Slot(SlottedItems slots, int slot) {
            this.slots = slots;
            this.slot = slot;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            ItemStack offered = resource.toStack((int) Math.min(maxAmount, resource.getItem().getDefaultMaxStackSize()));
            int fits = offered.getCount() - slots.insertItem(slot, offered, true).getCount();
            if (fits <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            slots.insertItem(slot, offered.copyWithCount(fits), false);
            return fits;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || !resource.matches(slots.getStackInSlot(slot))) {
                return 0;
            }
            int taken = slots.extractItem(slot, (int) Math.min(maxAmount, Integer.MAX_VALUE), true).getCount();
            if (taken <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            slots.extractItem(slot, taken, false);
            return taken;
        }

        @Override
        public boolean isResourceBlank() {
            return slots.getStackInSlot(slot).isEmpty();
        }

        @Override
        public ItemVariant getResource() {
            return ItemVariant.of(slots.getStackInSlot(slot));
        }

        @Override
        public long getAmount() {
            return slots.getStackInSlot(slot).getCount();
        }

        @Override
        public long getCapacity() {
            return slots.getSlotLimit(slot);
        }

        @Override
        protected ItemStack createSnapshot() {
            return slots.getStackInSlot(slot).copy();
        }

        @Override
        protected void readSnapshot(ItemStack snapshot) {
            slots.setStackInSlot(slot, snapshot);
        }
    }
}
