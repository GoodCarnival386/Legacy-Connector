package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Biomes a mod puts on the old biome map with a layer of its own. */
class BiomeMapEditsTest {
    private static final int OCEAN = 0, DESERT = 2, OIL = 50;

    private static BiomeMapEdits.BiomeMap map(java.util.function.IntBinaryOperator biome) {
        return (x, z, w, d) -> {
            int[] out = new int[256];
            for (int i = 0; i < w * d; i++) out[i] = biome.applyAsInt(x + i % w, z + i / w);
            return out;
        };
    }

    @Test
    void aFifthOfTheDesertsWeighsAFifthBesideThem() {
        var before = map((x, z) -> x < 0 ? OCEAN : DESERT);
        var after = map((x, z) -> x < 0 ? OCEAN : Math.floorMod(z, 5) == 0 ? OIL : DESERT);
        var edits = BiomeMapEdits.between(before, after, id -> id == OIL);
        assertEquals(1, edits.size());
        var oil = edits.get(0);
        assertEquals(OIL, oil.biome());
        assertEquals(DESERT, oil.replaced());
        assertEquals(0.2, oil.share(), 0.02);
        assertEquals(5, oil.weight(), "5 beside the 20 the desert keeps");
    }

    @Test
    void aRareEditIsFoundAndWeighsSomething() {
        // one spot of 1000 cells in 6000 a side, as a noise with a high threshold gives
        var after = map((x, z) -> Math.floorMod(x, 6000) < 1000 && Math.floorMod(z, 6000) < 1000 ? OIL : OCEAN);
        var edits = BiomeMapEdits.between(map((x, z) -> OCEAN), after, id -> id == OIL);
        assertEquals(1, edits.size());
        assertEquals(1, edits.get(0).weight());
    }

    @Test
    void aPeakInTheRightBiomeOnlyIsFound() {
        // a spot of 200 cells in 4000 a side, where one place in four is ocean
        var before = map((x, z) -> Math.floorMod(Math.floorDiv(x, 700) * 7 + Math.floorDiv(z, 700) * 3, 4) == 0 ? OCEAN : DESERT);
        var after = map((x, z) -> {
            boolean ocean = Math.floorMod(Math.floorDiv(x, 700) * 7 + Math.floorDiv(z, 700) * 3, 4) == 0;
            return ocean && Math.floorMod(x, 4000) < 200 && Math.floorMod(z, 4000) < 200 ? OIL : ocean ? OCEAN : DESERT;
        });
        var edits = BiomeMapEdits.between(before, after, id -> id == OIL);
        assertEquals(1, edits.size());
        assertEquals(OCEAN, edits.get(0).replaced());
        assertTrue(edits.get(0).share() < 0.02, "rare: " + edits.get(0).share());
    }

    @Test
    void vanillaBiomesThatOnlyMoveAreNoModsBiomes() {
        assertTrue(BiomeMapEdits.between(map((x, z) -> OCEAN), map((x, z) -> DESERT), id -> id == OIL).isEmpty());
    }

    @Test
    void aPooledArrayIsReadBeforeItIsUsedAgain() {
        int[] pool = new int[256];
        BiomeMapEdits.BiomeMap before = (x, z, w, d) -> { java.util.Arrays.fill(pool, DESERT); return pool; };
        BiomeMapEdits.BiomeMap after = (x, z, w, d) -> { java.util.Arrays.fill(pool, OIL); return pool; };
        assertEquals(1.0, BiomeMapEdits.between(before, after, id -> id == OIL).get(0).share());
    }
}
