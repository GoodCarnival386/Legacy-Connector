package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.neoforged.neoforge.fluids.FluidStack;

/** Forge's {@code IFluidTankProperties} until Forge 27: what one tank of a handler holds and takes. Forge 28 asks the handler by tank number. */
public interface TankProperties1143 {
    /** A copy of the content, null when the tank is empty. */
    FluidStack getContents();

    int getCapacity();

    boolean canFill();

    boolean canDrain();

    boolean canFillFluidType(FluidStack stack);

    boolean canDrainFluidType(FluidStack stack);
}
