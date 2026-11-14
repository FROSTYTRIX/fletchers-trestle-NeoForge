package net.frostytrix.fletcherstrestle.menu;

import net.frostytrix.fletcherstrestle.component.BowAssembly;
import net.frostytrix.fletcherstrestle.component.ModDataComponents;
import net.frostytrix.fletcherstrestle.recipe.ArrowRecipeInput;
import net.frostytrix.fletcherstrestle.recipe.FletchingRecipeInput;
import net.frostytrix.fletcherstrestle.recipe.ModRecipes;
import net.frostytrix.fletcherstrestle.material.MaterialResolver;
import net.frostytrix.fletcherstrestle.sound.WorkshopSounds;
import net.frostytrix.fletcherstrestle.tags.ModTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

public class FletchingMenu extends AbstractContainerMenu {
    public int activeTab = 0;
    public float customTuning = -1.0f; // Tracks the minigame score.

    private final Player player;
    private final Level level;

    public final Container craftSlots = new SimpleContainer(7) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    public Container getContainer() {
        return this.craftSlots;
    }

    public final ResultContainer resultSlots = new ResultContainer();

    // A part fits its slot if a material def accepts it, so a datapack's new parts
    // work without also joining the item tags. The tags remain a second way in.
    private boolean isLimb(ItemStack stack) {
        return stack.is(ModTags.Items.BOW_LIMBS)
                || MaterialResolver.resolveBowLimb(level.registryAccess(), stack).isPresent();
    }

    private boolean isRiser(ItemStack stack) {
        return stack.is(ModTags.Items.BOW_RISERS)
                || MaterialResolver.resolveBowRiser(level.registryAccess(), stack).isPresent();
    }

    private boolean isString(ItemStack stack) {
        return stack.is(ModTags.Items.BOW_STRINGS)
                || MaterialResolver.resolveBowString(level.registryAccess(), stack).isPresent();
    }

    private boolean isHead(ItemStack stack) {
        return stack.is(ModTags.Items.ARROW_HEADS)
                || MaterialResolver.resolveArrowHead(level.registryAccess(), stack).isPresent();
    }

    private boolean isShaft(ItemStack stack) {
        return stack.is(ModTags.Items.ROUGH_LIMBS)
                || MaterialResolver.resolveArrowShaft(level.registryAccess(), stack).isPresent();
    }

    private boolean isFletching(ItemStack stack) {
        return stack.is(ModTags.Items.ARROW_FLETCHING)
                || MaterialResolver.resolveArrowFletching(level.registryAccess(), stack).isPresent();
    }

    public FletchingMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(7));
    }

    public FletchingMenu(int containerId, Inventory playerInventory, Container container) {
        super(ModMenuTypes.FLETCHING_MENU.get(), containerId);
        this.player = playerInventory.player;
        this.level = playerInventory.player.level();

        // ==========================================
        // Output slot (index 0)
        // ==========================================
        this.addSlot(new Slot(this.resultSlots, 0, 124, 35) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }

            // The parts are only used up when the result is taken.
            @Override
            public void onTake(Player playerIn, ItemStack stack) {
                boolean restrung = FletchingMenu.this.isBenchWork()
                        && !FletchingMenu.this.craftSlots.getItem(3).isEmpty();
                if (restrung && playerIn instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                    net.frostytrix.fletcherstrestle.progression.ModCriteria.RESTRING.get().trigger(serverPlayer);
                }
                FletchingMenu.this.shrinkInputs();
                FletchingMenu.this.customTuning = -1.0f; // Reset tuning for the next craft
                super.onTake(playerIn, stack);
            }
        });

        // Tab 0: the bow (top limb, bottom limb, riser or a finished weapon for bench work, string)
        this.addSlot(new PartSlot(0, 45, 17, 0, this::isLimb));
        this.addSlot(new PartSlot(1, 45, 53, 0, this::isLimb));
        this.addSlot(new PartSlot(2, 21, 35, 0, stack -> isRiser(stack) || BenchWork.isFinishedWeapon(stack)));
        this.addSlot(new PartSlot(3, 69, 35, 0, this::isString));
        // Tab 1: the arrow (head, shaft, fletching)
        this.addSlot(new PartSlot(4, 66, 17, 1, this::isHead));
        this.addSlot(new PartSlot(5, 48, 35, 1, this::isShaft));
        this.addSlot(new PartSlot(6, 30, 53, 1, this::isFletching));

        // Player Inventory
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 8 + l * 18, 84 + i * 18));
            }
        }
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
    }

    /** A part slot on one of the table's tabs. A part the player sets in clunks into place. */
    private class PartSlot extends Slot {
        private final int tab;
        private final Predicate<ItemStack> accepts;

        PartSlot(int index, int x, int y, int tab, Predicate<ItemStack> accepts) {
            super(FletchingMenu.this.craftSlots, index, x, y);
            this.tab = tab;
            this.accepts = accepts;
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return accepts.test(stack);
        }

        @Override
        public boolean isActive() {
            return FletchingMenu.this.activeTab == tab;
        }

        @Override
        public void setByPlayer(@NotNull ItemStack newStack, @NotNull ItemStack oldStack) {
            super.setByPlayer(newStack, oldStack);
            if (!newStack.isEmpty() && !ItemStack.isSameItemSameComponents(newStack, oldStack)) {
                WorkshopSounds.playPartPlaced(level, player);
            }
        }
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);

        if (this.activeTab == 0 && isBenchWork()) {
            // A finished weapon in the riser slot: restring and/or retune it.
            this.resultSlots.setItem(0, BenchWork.result(this.level.registryAccess(),
                    this.craftSlots.getItem(2), this.craftSlots.getItem(3), this.customTuning));

        } else if (this.activeTab == 0) {
            // Check Bow Recipe
            FletchingRecipeInput input = new FletchingRecipeInput(
                    this.craftSlots.getItem(2), // Riser
                    this.craftSlots.getItem(0), // Top Limb
                    this.craftSlots.getItem(1), // Bottom Limb
                    this.craftSlots.getItem(3)  // String
            );

            var recipeHolder = this.level.getRecipeManager().getRecipeFor(ModRecipes.MODULAR_WEAPON_TYPE.get(), input, this.level);

            if (recipeHolder.isPresent()) {
                ItemStack output = recipeHolder.get().value().assemble(input, this.level.registryAccess());

                // Apply the minigame's tuning to the assembled weapon.
                if (this.customTuning != -1.0f) {
                    var base = output.get(ModDataComponents.BOW_ASSEMBLY.get());
                    if (base != null) {
                        // withTuning keeps every other part, including a
                        // composite's second wood.
                        output.set(ModDataComponents.BOW_ASSEMBLY.get(), base.withTuning(this.customTuning));
                    }
                }
                // The maker's stamp: whoever finishes it at the table.
                output.set(ModDataComponents.CRAFTED_BY.get(), this.player.getName().getString());
                this.resultSlots.setItem(0, output);
            } else {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
            }

        } else if (this.activeTab == 1) {
            // Check Arrow Recipe
            ArrowRecipeInput arrowInput = new ArrowRecipeInput(
                    this.craftSlots.getItem(4), // Head
                    this.craftSlots.getItem(5), // Shaft
                    this.craftSlots.getItem(6)  // Fletching
            );

            var arrowRecipeHolder = this.level.getRecipeManager().getRecipeFor(ModRecipes.MODULAR_ARROW_TYPE.get(), arrowInput, this.level);

            if (arrowRecipeHolder.isPresent()) {
                ItemStack output = arrowRecipeHolder.get().value().assemble(arrowInput, this.level.registryAccess());
                output.setCount(4);
                this.resultSlots.setItem(0, output);
            } else {
                this.resultSlots.setItem(0, ItemStack.EMPTY);
            }
        }

        // Tells the client UI to refresh the assemble button state
        this.broadcastChanges();
    }

    /** True when the bow tab holds a finished weapon to restring or retune rather than parts to assemble. */
    public boolean isBenchWork() {
        return this.activeTab == 0 && BenchWork.applies(
                this.craftSlots.getItem(2), this.craftSlots.getItem(0), this.craftSlots.getItem(1));
    }

    public void shrinkInputs() {
        int startSlot = activeTab == 0 ? 0 : 4;
        int endSlot = activeTab == 0 ? 4 : 7;
        for (int i = startSlot; i < endSlot; i++) {
            ItemStack stack = this.craftSlots.getItem(i);
            if (!stack.isEmpty()) stack.shrink(1);
        }
        this.slotsChanged(this.craftSlots);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return true;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.resultSlots.clearContent(); // Prevents ghost items dropping
        if (!player.level().isClientSide) {
            this.clearContainer(player, this.craftSlots);
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index == 0) {
                if (!this.moveItemStackTo(itemstack1, 8, 44, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(itemstack1, itemstack);
            } else if (index >= 1 && index < 8) {
                if (!this.moveItemStackTo(itemstack1, 8, 44, false)) return ItemStack.EMPTY;
            } else if (index >= 8 && index < 44) {
                if (this.activeTab == 0) {
                    if (isLimb(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 1, 3, false)) return ItemStack.EMPTY;
                    } else if (isRiser(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 3, 4, false)) return ItemStack.EMPTY;
                    } else if (isString(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 4, 5, false)) return ItemStack.EMPTY;
                    } else if (BenchWork.isFinishedWeapon(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 3, 4, false)) return ItemStack.EMPTY;
                    } else if (index >= 8 && index < 35) {
                        if (!this.moveItemStackTo(itemstack1, 35, 44, false)) return ItemStack.EMPTY;
                    } else if (index >= 35 && index < 44) {
                        if (!this.moveItemStackTo(itemstack1, 8, 35, false)) return ItemStack.EMPTY;
                    }
                } else if (this.activeTab == 1) {
                    // Route shift-clicked parts to the matching arrow slot by tag.
                    if (isHead(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 5, 6, false)) return ItemStack.EMPTY;
                    } else if (isShaft(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 6, 7, false)) return ItemStack.EMPTY;
                    } else if (isFletching(itemstack1)) {
                        if (!this.moveItemStackTo(itemstack1, 7, 8, false)) return ItemStack.EMPTY;
                    } else if (index >= 8 && index < 35) {
                        if (!this.moveItemStackTo(itemstack1, 35, 44, false)) return ItemStack.EMPTY;
                    } else if (index >= 35 && index < 44) {
                        if (!this.moveItemStackTo(itemstack1, 8, 35, false)) return ItemStack.EMPTY;
                    }
                }
            }
            if (itemstack1.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (itemstack1.getCount() == itemstack.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, itemstack1);
        }
        return itemstack;
    }
}