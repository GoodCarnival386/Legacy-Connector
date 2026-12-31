package org.kylebeep.legacyconnector.core;

import net.minecraft.world.TickRateManager;
import net.minecraft.world.level.Level;

/**
 * Whether a level runs this tick, or stands still ({@code /tick freeze}). The game asks this itself before its weather, scheduled ticks, block entities,
 * entities, particles and texture animations. The level and client tick events are posted in a frozen world too, so what the layer runs from them in place of
 * a part of the old world tick asks here. Players, windows, sounds and the tick events mods listen to go on, as they do for any mod.
 */
public final class WorldRuns {
    private WorldRuns() {}

    /** True while the level ticks, and for each tick of {@code /tick step}; true without a level. */
    public static boolean now(Level level) {
        return level == null || now(level.tickRateManager());
    }

    static boolean now(TickRateManager rates) {
        return rates == null || rates.runsNormally();
    }
}
