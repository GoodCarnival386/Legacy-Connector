package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.Level;

/** Forge 31's {@code IForgeDimension.SleepResult}: what a bed does in a dimension (since 1.16 the dimension type's {@code bed_works}). */
public enum LegacySleepResult1152 {
    ALLOW,
    DENY,
    BED_EXPLODES;

    /** {@code dimension.canSleepAt(player, pos)} of a dimension that does not override it. */
    static LegacySleepResult1152 of(Level level) {
        return level == null || level.dimensionType().bedWorks() ? ALLOW : BED_EXPLODES;
    }
}
