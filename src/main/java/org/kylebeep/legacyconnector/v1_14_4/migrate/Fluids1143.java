package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.IFluidTank;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Forge's fluid calls until Forge 27 (1.13.2 to 1.14.3): a boolean said whether to do it, no fluid was {@code null}, a handler described its tanks in an array
 * (forward/1.14.4/mc-calls.tsv; a 1.14.4 jar has none of these shapes).
 */
public final class Fluids1143 {
    private Fluids1143() {}

    public static FluidAction action(boolean act) {
        return act ? FluidAction.EXECUTE : FluidAction.SIMULATE;
    }

    /** Mods of the time ask {@code stack != null}. */
    public static FluidStack orNull(FluidStack stack) {
        return stack == null || stack.isEmpty() ? null : stack;
    }

    public static FluidStack stack(Fluid1143 fluid, int amount) {
        return fluid == null || fluid.game() == net.minecraft.world.level.material.Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid.game(), amount);
    }

    public static FluidStack stack(Fluid1143 fluid, int amount, CompoundTag tag) {
        FluidStack stack = stack(fluid, amount);
        if (tag != null && !stack.isEmpty()) org.kylebeep.legacyconnector.v1_20_1.migrate.Round3Compat.fluidSetTag(stack, tag.copy());
        return stack;
    }

    /** {@code stack.getFluid()}. */
    public static Fluid1143 fluid(FluidStack stack) {
        return Fluid1143.of(stack.getFluid());
    }

    /** {@code stack.getLocalizedName()}. */
    public static String name(FluidStack stack) {
        return stack.getHoverName().getString();
    }

    public static int fill(IFluidHandler handler, FluidStack stack, boolean act) {
        return stack == null ? 0 : handler.fill(stack, action(act));
    }

    public static FluidStack drain(IFluidHandler handler, FluidStack stack, boolean act) {
        return stack == null ? null : orNull(handler.drain(stack, action(act)));
    }

    public static FluidStack drain(IFluidHandler handler, int amount, boolean act) {
        return orNull(handler.drain(amount, action(act)));
    }

    public static int fillTank(IFluidTank tank, FluidStack stack, boolean act) {
        return stack == null ? 0 : tank.fill(stack, action(act));
    }

    public static FluidStack drainTank(IFluidTank tank, int amount, boolean act) {
        return orNull(tank.drain(amount, action(act)));
    }

    /** {@code tank.getFluid()}. */
    public static FluidStack content(IFluidTank tank) {
        return orNull(tank.getFluid());
    }

    /** {@code handler.getTankProperties()}. */
    public static TankProperties1143[] tankProperties(IFluidHandler handler) {
        TankProperties1143[] all = new TankProperties1143[handler.getTanks()];
        for (int i = 0; i < all.length; i++) all[i] = new Tank(handler, i);
        return all;
    }

    /** One tank of a handler; whether it lets go of a fluid shows in a simulated drain. */
    private record Tank(IFluidHandler handler, int index) implements TankProperties1143 {
        @Override
        public FluidStack getContents() {
            FluidStack stack = orNull(handler.getFluidInTank(index));
            return stack == null ? null : stack.copy();
        }

        @Override
        public int getCapacity() {
            return handler.getTankCapacity(index);
        }

        @Override
        public boolean canFill() {
            return !(handler instanceof FluidTank1143 tank) || tank.canFill();
        }

        @Override
        public boolean canDrain() {
            return !(handler instanceof FluidTank1143 tank) || tank.canDrain();
        }

        @Override
        public boolean canFillFluidType(FluidStack stack) {
            return stack != null && !stack.isEmpty() && handler.isFluidValid(index, stack);
        }

        @Override
        public boolean canDrainFluidType(FluidStack stack) {
            return stack != null && !stack.isEmpty() && !handler.drain(stack.copyWithAmount(1), FluidAction.SIMULATE).isEmpty();
        }
    }

    /** {@code FluidRegistry.enableUniversalBucket()}: every fluid has its bucket item now. */
    public static final class Registry {
        private static boolean bucket;

        public static void enableUniversalBucket() {
            bucket = true;
        }

        public static boolean isUniversalBucketEnabled() {
            return bucket;
        }
    }
}
