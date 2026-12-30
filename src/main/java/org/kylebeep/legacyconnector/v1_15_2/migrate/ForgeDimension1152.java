package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.Level;

/** Forge 25 to 31's {@code IForgeDimension}, the interface Forge put on the game's {@code Dimension} ({@link LegacyDimension1152}); mods take it as a parameter's type. */
public interface ForgeDimension1152 {
    LegacyDimension1152 getDimension();

    Level getWorld();

    double getMovementFactor();

    boolean isDaytime();

    float getCurrentMoonPhaseFactor(long time);
}
