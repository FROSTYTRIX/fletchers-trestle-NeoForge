package net.frostytrix.fletcherstrestle.neoforge.storage;

import net.frostytrix.fletcherstrestle.storage.SlottedItems;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** {@link SlottedItems} as NeoForge's item handler, for hoppers and pipes. */
public record SlotsHandler(SlottedItems slots) implements IItemHandler {
    @Override
    public int getSlots() {
        return slots.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slots.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return slots.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return slots.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return slots.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slots.isItemValid(slot, stack);
    }
}
