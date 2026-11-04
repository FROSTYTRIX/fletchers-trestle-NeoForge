package net.frostytrix.fletcherstrestle.fabric.storage;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.frostytrix.fletcherstrestle.fluid.LiquidStack;
import net.frostytrix.fletcherstrestle.storage.LiquidTank;

/**
 * A {@link LiquidTank} as a Fabric fluid storage, for buckets and pipes. Fabric counts in droplets,
 * 81 to the millibucket; amounts that aren't whole millibuckets are left alone.
 */
public class TankStorage extends SnapshotParticipant<LiquidStack> implements SingleSlotStorage<FluidVariant> {
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    private final LiquidTank tank;

    public TankStorage(LiquidTank tank) {
        this.tank = tank;
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        LiquidStack offered = new LiquidStack(resource.getFluid(), millibuckets(maxAmount), resource.getComponents());
        int fits = tank.fill(offered, LiquidTank.Action.SIMULATE);
        if (fits <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        return tank.fill(offered.copyWithAmount(fits), LiquidTank.Action.EXECUTE) * DROPLETS_PER_MB;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        if (resource.isBlank() || !resource.equals(getResource())) {
            return 0;
        }
        int wanted = millibuckets(maxAmount);
        if (wanted <= 0 || tank.getFluidAmount() <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        return tank.drain(wanted, LiquidTank.Action.EXECUTE).getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public boolean isResourceBlank() {
        return tank.isEmpty();
    }

    @Override
    public FluidVariant getResource() {
        LiquidStack fluid = tank.getFluid();
        return fluid.isEmpty() ? FluidVariant.blank() : FluidVariant.of(fluid.getFluid(), fluid.getComponentsPatch());
    }

    @Override
    public long getAmount() {
        return tank.getFluidAmount() * DROPLETS_PER_MB;
    }

    @Override
    public long getCapacity() {
        return tank.getCapacity() * DROPLETS_PER_MB;
    }

    @Override
    protected LiquidStack createSnapshot() {
        return tank.getFluid().copy();
    }

    @Override
    protected void readSnapshot(LiquidStack snapshot) {
        tank.restore(snapshot);
    }

    private static int millibuckets(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB);
    }
}
