package org.kylebeep.legacyconnector.core.host;

/** How far away an old mod's entity is still sent to the players, as the mod registered it. */
public final class TrackingRange {
    private TrackingRange() {}

    /**
     * The range in chunks, the modern unit, rounded up so that nobody loses sight of the entity earlier than before. Without a range (an entry registered
     * with no tracker, which the old game tracked by its class) it is 64 blocks.
     */
    public static int chunks(int blocks) {
        return blocks <= 0 ? 4 : (int) ((blocks + 15L) / 16L);
    }
}
