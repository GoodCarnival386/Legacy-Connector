package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Forge's {@code FluidTank} until Forge 27: it could be closed for filling or draining and named its block entity. The calls with a boolean ("do it") come here;
 * other mods reach the same tank through today's methods.
 */
public class FluidTank1143 extends FluidTank {
    protected BlockEntity tile;
    protected boolean canFill = true;
    protected boolean canDrain = true;

    public FluidTank1143(int capacity) {
        super(capacity);
    }

    public FluidTank1143(FluidStack stack, int capacity) {
        super(capacity);
        if (stack != null) fluid = stack;
    }

    public FluidTank1143(Fluid1143 fluid, int amount, int capacity) {
        this(Fluids1143.stack(fluid, amount), capacity);
    }

    @Override
    public void setFluid(FluidStack stack) {
        super.setFluid(stack == null ? FluidStack.EMPTY : stack);
    }

    public void setTileEntity(BlockEntity tile) {
        this.tile = tile;
    }

    public boolean canFill() {
        return canFill;
    }

    public boolean canDrain() {
        return canDrain;
    }

    public void setCanFill(boolean canFill) {
        this.canFill = canFill;
    }

    public void setCanDrain(boolean canDrain) {
        this.canDrain = canDrain;
    }

    public boolean canFillFluidType(FluidStack stack) {
        return canFill();
    }

    public boolean canDrainFluidType(FluidStack stack) {
        return stack != null && !stack.isEmpty() && canDrain();
    }

    /** Today's question whether the tank takes a fluid, answered by the mod's {@code canFillFluidType}. */
    @Override
    public boolean isFluidValid(FluidStack stack) {
        return super.isFluidValid(stack) && canFillFluidType(stack);
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        return canDrainFluidType(getFluid()) ? super.drain(stack, action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        return canDrainFluidType(getFluid()) ? super.drain(amount, action) : FluidStack.EMPTY;
    }

    public int fill(FluidStack stack, boolean act) {
        return stack == null ? 0 : fill(stack, Fluids1143.action(act));
    }

    public FluidStack drain(FluidStack stack, boolean act) {
        return stack == null ? null : Fluids1143.orNull(drain(stack, Fluids1143.action(act)));
    }

    public FluidStack drain(int amount, boolean act) {
        return Fluids1143.orNull(drain(amount, Fluids1143.action(act)));
    }

    /** Fills without asking {@link #canFillFluidType}: the machine's own output. */
    public int fillInternal(FluidStack stack, boolean act) {
        if (stack == null) return 0;
        boolean open = canFill;
        canFill = true;
        try {
            return fill(stack, act);
        } finally {
            canFill = open;
        }
    }

    /** Drains without asking {@link #canDrainFluidType}: the machine's own use. */
    public FluidStack drainInternal(int amount, boolean act) {
        return Fluids1143.orNull(super.drain(amount, Fluids1143.action(act)));
    }

    public FluidStack drainInternal(FluidStack stack, boolean act) {
        return stack == null ? null : Fluids1143.orNull(super.drain(stack, Fluids1143.action(act)));
    }

    public FluidTank1143 readFromNBT(net.minecraft.nbt.CompoundTag tag) {
        legacyconnector.v1_20_1.ForgeApi1201.tankRead(this, tag);
        return this;
    }

    public net.minecraft.nbt.CompoundTag writeToNBT(net.minecraft.nbt.CompoundTag tag) {
        return legacyconnector.v1_20_1.ForgeApi1201.tankWrite(this, tag);
    }

    public TankProperties1143[] getTankProperties() {
        return Fluids1143.tankProperties(this);
    }
}
