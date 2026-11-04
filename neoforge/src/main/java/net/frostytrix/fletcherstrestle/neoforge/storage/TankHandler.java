package net.frostytrix.fletcherstrestle.neoforge.storage;

import net.frostytrix.fletcherstrestle.storage.LiquidTank;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** A {@link LiquidTank} as NeoForge's fluid handler, for pipes, pumps and buckets. */
public record TankHandler(LiquidTank tank) implements IFluidHandler {
    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        return NeoForgeFluids.toNeo(tank.getFluid());
    }

    @Override
    public int getTankCapacity(int index) {
        return tank.getCapacity();
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return tank.isFluidValid(NeoForgeFluids.fromNeo(stack));
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return tank.fill(NeoForgeFluids.fromNeo(resource), action(action));
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return NeoForgeFluids.toNeo(tank.drain(NeoForgeFluids.fromNeo(resource), action(action)));
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return NeoForgeFluids.toNeo(tank.drain(maxDrain, action(action)));
    }

    private static LiquidTank.Action action(FluidAction action) {
        return action.execute() ? LiquidTank.Action.EXECUTE : LiquidTank.Action.SIMULATE;
    }
}
