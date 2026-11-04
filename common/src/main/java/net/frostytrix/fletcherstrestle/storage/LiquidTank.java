package net.frostytrix.fletcherstrestle.storage;

import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import java.util.function.Predicate;

/**
 * A single tank of one fluid. Override {@link #onContentsChanged()} to save and sync. Each loader
 * shows it to other mods' pipes and buckets in its own way. Saves like NeoForge's FluidTank.
 */
public class LiquidTank {
    public enum Action {
        EXECUTE, SIMULATE;

        public boolean execute() {
            return this == EXECUTE;
        }
    }

    protected final int capacity;
    protected final Predicate<LiquidStack> validator;
    protected LiquidStack fluid = LiquidStack.EMPTY;

    public LiquidTank(int capacity) {
        this(capacity, stack -> true);
    }

    public LiquidTank(int capacity, Predicate<LiquidStack> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    public LiquidStack getFluid() {
        return fluid;
    }

    public void setFluid(LiquidStack stack) {
        this.fluid = stack;
    }

    /** Puts the tank back as it was (an undone transfer), and says so. */
    public void restore(LiquidStack stack) {
        this.fluid = stack;
        onContentsChanged();
    }

    public int getFluidAmount() {
        return fluid.getAmount();
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    public boolean isFluidValid(LiquidStack stack) {
        return validator.test(stack);
    }

    /** Fills as much of {@code resource} as fits, and returns how much that was. */
    public int fill(LiquidStack resource, Action action) {
        if (resource.isEmpty() || !isFluidValid(resource)) {
            return 0;
        }
        if (!fluid.isEmpty() && !LiquidStack.isSameFluidSameComponents(fluid, resource)) {
            return 0;
        }
        int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
        if (filled <= 0) {
            return 0;
        }
        if (action.execute()) {
            if (fluid.isEmpty()) {
                fluid = resource.copyWithAmount(filled);
            } else {
                fluid.grow(filled);
            }
            onContentsChanged();
        }
        return filled;
    }

    /** Takes out up to {@code maxDrain} of whatever is in the tank. */
    public LiquidStack drain(int maxDrain, Action action) {
        int drained = Math.min(maxDrain, fluid.getAmount());
        if (drained <= 0) {
            return LiquidStack.EMPTY;
        }
        LiquidStack out = fluid.copyWithAmount(drained);
        if (action.execute()) {
            fluid.shrink(drained);
            if (fluid.isEmpty()) {
                fluid = LiquidStack.EMPTY;
            }
            onContentsChanged();
        }
        return out;
    }

    /** Takes out up to {@code resource}'s amount, if the tank holds that fluid. */
    public LiquidStack drain(LiquidStack resource, Action action) {
        if (resource.isEmpty() || !LiquidStack.isSameFluidSameComponents(fluid, resource)) {
            return LiquidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    protected void onContentsChanged() {
    }

    public LiquidTank readFromNBT(HolderLookup.Provider registries, CompoundTag tag) {
        fluid = LiquidStack.parseOptional(registries, tag.getCompound("Fluid"));
        return this;
    }

    public CompoundTag writeToNBT(HolderLookup.Provider registries, CompoundTag tag) {
        if (!fluid.isEmpty()) {
            tag.put("Fluid", fluid.save(registries));
        }
        return tag;
    }
}
