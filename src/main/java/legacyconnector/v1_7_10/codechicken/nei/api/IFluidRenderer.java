package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;

/** Draws a fluid as a 16x16 icon in place of its texture. */
public interface IFluidRenderer {
    void renderFluid(Fluid fluid, int x, int y);
}
