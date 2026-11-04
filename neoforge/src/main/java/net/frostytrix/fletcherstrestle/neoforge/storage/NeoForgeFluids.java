package net.frostytrix.fletcherstrestle.neoforge.storage;

import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** Between the mod's {@link LiquidStack} and NeoForge's FluidStack. */
public final class NeoForgeFluids {
    private NeoForgeFluids() {
    }

    public static FluidStack toNeo(LiquidStack stack) {
        return stack.isEmpty() ? FluidStack.EMPTY
                : new FluidStack(stack.getFluid().builtInRegistryHolder(), stack.getAmount(), stack.getComponentsPatch());
    }

    public static LiquidStack fromNeo(FluidStack stack) {
        return stack.isEmpty() ? LiquidStack.EMPTY
                : new LiquidStack(stack.getFluid(), stack.getAmount(), stack.getComponentsPatch());
    }
}
