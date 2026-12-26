package org.kylebeep.legacyconnector.core;

/**
 * Item durability across the version boundary. Up to 1.12.2 a stack broke once its damage went past the maximum (maximum + 1 uses); a modern stack
 * breaks on reaching it and clamps damage there, so a legacy item's modern durability is one higher than the number the mod states.
 */
public final class LegacyDurability {
    private LegacyDurability() {
    }

    public static int modern(int legacyMax) {
        return legacyMax > 0 && legacyMax < Integer.MAX_VALUE ? legacyMax + 1 : legacyMax;
    }
}
