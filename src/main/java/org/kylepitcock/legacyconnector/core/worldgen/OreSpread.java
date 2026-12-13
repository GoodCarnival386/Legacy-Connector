package org.kylepitcock.legacyconnector.core.worldgen;

/**
 * Where a legacy ore vein of a shifted-mode generator lands (see {@code deepLayer.spread}). A generator runs twice, with the same random
 * sequence: once at its own heights (the normal pass) and once with legacy y=0 at the world bottom (the shifted pass). Each ore VEIN is
 * kept by exactly one of the two:
 * <ul>
 * <li>a vein whose first block is at or above legacy y=64 (above sea level) stays at its own height (normal pass);</li>
 * <li>a vein that starts below it goes to one of the two places by a hash of where it starts: at its legacy height (legacy 0-63 = modern 0-63),
 * or moved down to the bottom (legacy 0-63 = modern -64..-1). So legacy 0-63 is spread over modern -64..63 and no band is left empty;
 * a vein is never cut, it moves as a whole (a vein that reaches above y=64 from below goes with its origin).</li>
 * </ul>
 * A vein is the run of ore writes that stay within {@link #REACH} blocks of its first write (the generator writes a vein in one go).
 * Bedrock-floor ores are not spread: they always land on the real floor.
 */
public final class OreSpread {
    /** Legacy sea level: a vein starting at or above it is not moved. */
    public static final int PIVOT = 64;
    /** Writes within this many blocks (each axis) of a vein's first write belong to the same vein (WorldGenMinable's largest veins are 2 x 16/8 wide). */
    public static final int REACH = 10;

    private OreSpread() {}

    private static final ThreadLocal<int[]> ANCHOR = new ThreadLocal<>();
    private static volatile int enabled = -1;

    /** {@code deepLayer.spread} (on): off keeps the pure shift of every ore (all ores at legacy y - 64). */
    public static boolean enabled() {
        int e = enabled;
        if (e < 0) enabled = e = org.kylepitcock.legacyconnector.core.LegacyConfig.deepSpread() ? 1 : 0;
        return e == 1;
    }

    /**
     * Whether the vein this ore write (legacy coordinates) belongs to stays at its legacy height (true) or is moved down to the world
     * bottom (false). Never throws.
     */
    public static boolean natural(int x, int y, int z) {
        if (!enabled()) return false;
        int[] a = ANCHOR.get();
        if (a == null) ANCHOR.set(a = new int[4]);
        else if (a[3] == 1 && Math.abs(x - a[0]) <= REACH && Math.abs(y - a[1]) <= REACH && Math.abs(z - a[2]) <= REACH) return natural(a);
        a[0] = x;
        a[1] = y;
        a[2] = z;
        a[3] = 1;
        return natural(a);
    }

    private static boolean natural(int[] a) {
        return decide(a[0], a[1], a[2]);
    }

    /** The choice for a vein starting at the given legacy position (deterministic: both passes agree). */
    public static boolean decide(int x, int y, int z) {
        if (y >= PIVOT) return true;
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return (h & 1) == 0;
    }

    /**
     * Whether a write is refused by the ore partition. The shifted pass keeps only ore writes, the normal pass keeps all but them; of the
     * ore writes, the shifted pass keeps the veins that are moved down, the normal pass those that stay.
     *
     * @param natural whether the write's vein stays at its legacy height
     */
    public static boolean refuse(boolean ore, boolean bedrockOre, boolean shiftedPass, boolean natural) {
        if (bedrockOre) return !shiftedPass; // the floor of the world is only reached by the shifted pass
        if (!ore) return shiftedPass;
        return shiftedPass == natural;
    }

    /** Forgets the vein being tracked on this thread (tests). */
    public static void reset() {
        ANCHOR.remove();
    }
}
