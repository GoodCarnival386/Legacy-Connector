package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

/** The arrays of both {@code IntCache} shims: a biome layer that goes a little past its window did not fail in the original game. */
class IntCacheLengthTest {
    private static void check(IntFunction<int[]> cache) {
        assertEquals(256, cache.apply(1).length);
        assertEquals(256, cache.apply(256).length, "every small request has the original's length");
        for (int side : new int[] {17, 41, 130, 600}) {
            int[] window = cache.apply(side * side);
            // one cell past the window, and one whole row
            assertDoesNotThrow(() -> window[side * side] = 1, "side " + side);
            assertDoesNotThrow(() -> window[side * side + side - 1] = 1, "side " + side);
            int[] again = cache.apply(side * side);
            assertNotSame(window, again);
            assertEquals(window.length, again.length);
        }
        int length = cache.apply(1681).length;
        cache.apply(1 << 20);
        assertEquals(length, cache.apply(1681).length, "a large request does not change the later ones");
    }

    @Test
    void a1710LayerMayGoPastItsWindow() {
        check(legacyconnector.v1_7_10.net.minecraft.world.gen.layer.IntCache::getIntCache);
    }

    @Test
    void a1122LayerMayGoPastItsWindow() {
        check(legacyconnector.v1_12_2.net.minecraft.world.gen.layer.IntCache::getIntCache);
    }
}
