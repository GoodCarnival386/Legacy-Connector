package org.kylepitcock.legacyconnector.v1_7_10.bridge;

/**
 * {@code chunk.getBlockStorageArray()[y >> 4]} of legacy code (1.7.10 and 1.12.2 alike; the loader rewrites the array read, see
 * {@code ChunkSectionIndexRewriter}). The legacy array holds the 16 sections of heights 0..255; a position below 0 or above 255 of the modern world has no
 * section in it and reads as an empty one (null), instead of throwing.
 */
public final class ChunkSections {
    private ChunkSections() {}

    public static Object section(Object[] sections, int index) {
        return index >= 0 && index < sections.length ? sections[index] : null;
    }
}
