package org.kylebeep.legacyconnector.core;

/**
 * Item durability across the version boundary. Up to 1.12.2 a stack broke once its damage went past the maximum (maximum + 1 uses); a modern stack
 * breaks on reaching it and clamps damage there, so a legacy item's modern durability is one higher than the number the mod states.
 */
public final class LegacyDurability {
    /**
     * The maximum of a stack its item gives none (0 or less): up to 1.12.2 such a stack could not be damaged and never broke, while the modern game
     * breaks a stack whose damage reaches the maximum. Not {@code Integer.MAX_VALUE}: the crafting grid, the grindstone and the anvil add two maxima
     * and multiply one by up to 12.
     */
    public static final int UNBREAKING = 1 << 27;

    private LegacyDurability() {
    }

    /** The damage a use does to a stack of this maximum: none to one that never wears out. */
    public static int wear(int modernMax, int amount) {
        return modernMax == UNBREAKING ? 0 : amount;
    }

    public static int modern(int legacyMax) {
        return legacyMax > 0 && legacyMax < Integer.MAX_VALUE ? legacyMax + 1 : legacyMax;
    }
}
