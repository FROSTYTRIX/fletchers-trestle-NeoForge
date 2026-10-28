package net.frostytrix.fletcherstrestle.item.custom;

import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.enchantment.ModEnchantments;
import net.frostytrix.fletcherstrestle.menu.QuiverMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

public class ModularQuiverItem extends Item {
    /** How well it takes enchantments at the table, as for armour of the same material. */
    private final int enchantability;

    public ModularQuiverItem(Properties properties, int enchantability) {
        super(properties.stacksTo(1)); // Quivers shouldn't stack
        this.enchantability = enchantability;
    }

    // Vanilla only enchants items that wear out, and a quiver never does.
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantability;
    }


    @Override
    public boolean overrideOtherStackedOnMe(ItemStack quiver, ItemStack carriedStack, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;

        List<ItemStack> list = getQuiverContents(quiver);

        if (carriedStack.isEmpty()) {
            int selected = quiver.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);

            if (selected < list.size() && !list.get(selected).isEmpty()) {
                access.set(list.get(selected).copy());
                list.set(selected, ItemStack.EMPTY);
                saveQuiverContents(quiver, list);
                return true;
            }
        }
        else if (carriedStack.getItem() instanceof ArrowItem) {
            return insert(quiver, carriedStack);
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        int selected = stack.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
        tooltipComponents.add(Component.translatable("gui.fletcherstrestle.selected_slot", selected + 1).withStyle(ChatFormatting.GOLD));

        List<ItemStack> list = getQuiverContents(stack);
        if (!list.get(selected).isEmpty()) {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.loaded", list.get(selected).getHoverName()).withStyle(ChatFormatting.GRAY));
        } else {
            tooltipComponents.add(Component.translatable("gui.fletcherstrestle.loaded",
                    Component.translatable("gui.fletcherstrestle.empty")).withStyle(ChatFormatting.DARK_GRAY));
        }
    }


    /**
     * Moves as many of {@code arrows} into the quiver as fit: matching stacks are
     * topped up first, then empty slots filled. Shrinks {@code arrows}; true if
     * any moved.
     */
    public static boolean insert(ItemStack quiver, ItemStack arrows) {
        if (!(arrows.getItem() instanceof ArrowItem)) return false;
        int maxSlots = quiver.getOrDefault(ModDataComponents.MAX_QUIVER_SLOTS.get(), 9);
        List<ItemStack> list = getQuiverContents(quiver);
        int slots = Math.min(maxSlots, list.size());
        int before = arrows.getCount();
        for (int i = 0; i < slots && !arrows.isEmpty(); i++) {
            ItemStack inSlot = list.get(i);
            if (ItemStack.isSameItemSameComponents(inSlot, arrows) && inSlot.getCount() < inSlot.getMaxStackSize()) {
                int transfer = Math.min(inSlot.getMaxStackSize() - inSlot.getCount(), arrows.getCount());
                inSlot.grow(transfer);
                arrows.shrink(transfer);
            }
        }
        for (int i = 0; i < slots && !arrows.isEmpty(); i++) {
            if (list.get(i).isEmpty()) {
                list.set(i, arrows.copy());
                arrows.setCount(0);
            }
        }
        if (arrows.getCount() == before) return false;
        saveQuiverContents(quiver, list);
        return true;
    }

    /**
     * Gathering: moves picked-up arrows into the player's Gathering quivers, in
     * inventory order, before they reach the inventory. Shrinks {@code arrows};
     * true if any moved.
     */
    public static boolean gather(Player player, ItemStack arrows) {
        if (!(arrows.getItem() instanceof ArrowItem)) return false;
        boolean moved = false;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && !arrows.isEmpty(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof ModularQuiverItem
                    && ModEnchantments.has(stack, ModEnchantments.GATHERING)) {
                moved |= insert(stack, arrows);
            }
        }
        return moved;
    }

    /**
     * Sorting: merges matching arrows into as few stacks as they fit in and packs
     * the loaded slots to the front, empty ones last. The selection stays on the
     * arrow it pointed at, or the first loaded slot if it pointed at nothing.
     * Does nothing to a quiver without Sorting.
     */
    public static void tidy(ItemStack quiver) {
        if (!ModEnchantments.has(quiver, ModEnchantments.SORTING)) return;
        List<ItemStack> list = getQuiverContents(quiver);
        int slots = Math.min(quiver.getOrDefault(ModDataComponents.MAX_QUIVER_SLOTS.get(), 9), list.size());
        int selected = quiver.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
        ItemStack chosen = selected >= 0 && selected < slots ? list.get(selected).copy() : ItemStack.EMPTY;

        List<ItemStack> packed = new java.util.ArrayList<>();
        for (int i = 0; i < slots; i++) {
            ItemStack stack = list.get(i).copy();
            for (ItemStack into : packed) {
                if (stack.isEmpty()) break;
                if (ItemStack.isSameItemSameComponents(into, stack) && into.getCount() < into.getMaxStackSize()) {
                    int transfer = Math.min(into.getMaxStackSize() - into.getCount(), stack.getCount());
                    into.grow(transfer);
                    stack.shrink(transfer);
                }
            }
            if (!stack.isEmpty()) {
                packed.add(stack);
            }
        }

        int newSelected = 0;
        for (int i = 0; i < packed.size(); i++) {
            if (!chosen.isEmpty() && ItemStack.isSameItemSameComponents(packed.get(i), chosen)) {
                newSelected = i;
                break;
            }
        }
        for (int i = 0; i < list.size(); i++) {
            list.set(i, i < packed.size() ? packed.get(i) : ItemStack.EMPTY);
        }
        writeQuiverContents(quiver, list);
        quiver.set(ModDataComponents.QUIVER_SELECTED_SLOT.get(), newSelected);
    }

    /**
     * Takes one arrow from the selected slot, moving the selection on to the next
     * loaded slot when that one is empty. Empty if the quiver holds no arrows.
     */
    public static ItemStack takeOne(ItemStack quiver) {
        int maxSlots = quiver.getOrDefault(ModDataComponents.MAX_QUIVER_SLOTS.get(), 9);
        List<ItemStack> list = getQuiverContents(quiver);
        int slots = Math.min(maxSlots, list.size());
        int selected = quiver.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
        for (int step = 0; step < slots; step++) {
            int slot = Math.floorMod(selected + step, slots);
            if (!list.get(slot).isEmpty()) {
                ItemStack one = list.get(slot).split(1);
                if (slot != selected) {
                    quiver.set(ModDataComponents.QUIVER_SELECTED_SLOT.get(), slot);
                }
                // After the selection, so a Sorting quiver's tidy keeps it on this arrow.
                saveQuiverContents(quiver, list);
                return one;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Whether any slot holds arrows. */
    public static boolean hasArrows(ItemStack quiver) {
        for (ItemStack stack : getQuiverContents(quiver)) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    /** The arrows in the selected slot, or an empty stack. Drawn sticking out of the quiver. */
    public static ItemStack selectedArrows(ItemStack quiver) {
        List<ItemStack> contents = getQuiverContents(quiver);
        int selected = quiver.getOrDefault(ModDataComponents.QUIVER_SELECTED_SLOT.get(), 0);
        return selected >= 0 && selected < contents.size() ? contents.get(selected) : ItemStack.EMPTY;
    }
    public static List<ItemStack> getQuiverContents(ItemStack quiver) {
        ItemContainerContents contents = quiver.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        NonNullList<ItemStack> list = NonNullList.withSize(9, ItemStack.EMPTY);
        contents.copyInto(list);
        return list;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new QuiverMenu(id, inv),
                    Component.translatable("gui.fletcherstrestle.quiver")
            ));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Stores {@code list} as the quiver's contents, then tidies a Sorting quiver. */
    public static void saveQuiverContents(ItemStack quiver, List<ItemStack> list) {
        writeQuiverContents(quiver, list);
        tidy(quiver);
    }

    /**
     * Stores {@code list} exactly as given. The quiver screen saves this way while
     * it is open, so a Sorting quiver doesn't rearrange under the cursor; it
     * tidies when the screen closes.
     */
    public static void writeQuiverContents(ItemStack quiver, List<ItemStack> list) {
        quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    }
}