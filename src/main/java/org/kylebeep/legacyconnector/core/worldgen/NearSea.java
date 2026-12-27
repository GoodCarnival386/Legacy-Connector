package org.kylebeep.legacyconnector.core.worldgen;

import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Whether an ocean lies beside a place. The old shore layer turned a cell of land that has the ocean on one of its four sides into the biome's shore; two
 * zooms follow it, so its cell is 16 blocks wide.
 */
final class NearSea {
    /** The width of the old shore, in quarts. */
    static final int WIDTH = 4;
    private static final int SIZE = 1 << 14;

    @FunctionalInterface
    interface Sea {
        boolean at(int x, int z);
    }

    private final Sea sea;
    /** Answers by place, the newest in its slot: neighbours ask for the same ones. A slot is one number, so any thread may write it. */
    private final AtomicLongArray known = new AtomicLongArray(SIZE);

    NearSea(Sea sea) {
        this.sea = sea;
    }

    boolean beside(int x, int z) {
        for (int i = 1; i <= WIDTH; i++) if (sea(x + i, z) || sea(x - i, z) || sea(x, z + i) || sea(x, z - i)) return true;
        return false;
    }

    private boolean sea(int x, int z) {
        // 30 bits for each coordinate, one for "asked", one for the answer
        long place = (x & 0x3FFFFFFFL) << 32 | (z & 0x3FFFFFFFL) << 2 | 1;
        int slot = (x & 127) << 7 | z & 127;
        long there = known.get(slot);
        if ((there & ~2L) == place) return (there & 2) != 0;
        boolean ocean = sea.at(x, z);
        known.set(slot, ocean ? place | 2 : place);
        return ocean;
    }
}
