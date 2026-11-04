package net.frostytrix.fletcherstrestle.storage;

import net.minecraft.world.item.ItemStack;

/** Item slots other things (hoppers, pipes, players) can put into and take from. */
public interface SlottedItems {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    /** Puts the stack in, or as much as fits; returns what's left. */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    /** Takes up to {@code amount} out; returns what came out. */
    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
