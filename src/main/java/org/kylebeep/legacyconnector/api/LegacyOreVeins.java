package org.kylebeep.legacyconnector.api;

import org.kylebeep.legacyconnector.core.worldgen.OreSpread;

/**
 * How deep the ore veins of legacy generators land (API 0.5). The layer spreads a vein that starts below y=64 of the old world over the deeper
 * modern one: it stays, or sinks by one of a few evenly spaced depths, each with the same chance. An addon can hand in a rule of its own, for another
 * curve over the heights; how many veins there are and what they look like is not up to the rule.
 */
public final class LegacyOreVeins {
    private LegacyOreVeins() {}

    /** Says how far one vein sinks. */
    @FunctionalInterface
    public interface VeinDepth {
        /**
         * The choice for one vein: 0 stays at its own height, {@code choices - 1} sinks all the way (legacy y=0 at the bottom of the world), the ones between
         * lie evenly between. The answer may depend on the arguments only: several passes and threads ask for the same vein and have to be told the same.
         * An answer outside the range, or an exception, leaves the vein to the layer.
         *
         * @param y       the height the vein starts at in the old world, below 64
         * @param choices how many choices there are ({@code deepLayer.spreadSteps}, 5 by default; fewer in a world that is less deep)
         * @param roll    the vein's own number, evenly between 0 (included) and 1 (excluded)
         */
        int choose(int y, int choices, double roll);
    }

    /**
     * Uses {@code rule} from now on, in place of any earlier one; {@code null} goes back to the layer's own. Call it before a world is made or loaded (while the
     * addon starts). Ores that are not spread ({@code deepLayer.spread = false}, {@code deepLayer.unspreadMods}, split mode) are not asked about.
     */
    public static void sinkBy(VeinDepth rule) {
        OreSpread.rule(rule == null ? null : rule::choose);
    }
}
