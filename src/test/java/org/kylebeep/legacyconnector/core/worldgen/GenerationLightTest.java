package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GenerationLightTest {
    @Test
    void underTreesEveryBlockTakesAtLeastOne() {
        // leaves at 74 and 73, air down to the ground at 70
        assertEquals(15, GenerationLight.column(75, 75, y -> 1));
        assertEquals(14, GenerationLight.column(74, 75, y -> y >= 73 ? 1 : 0));
        assertEquals(12, GenerationLight.column(72, 75, y -> y >= 73 ? 1 : 0));
        assertEquals(10, GenerationLight.column(70, 75, y -> y >= 73 ? 1 : 0));
    }

    /** A fence or glass over open ground takes nothing; under the first block that does, they take one like air. */
    @Test
    void whatLetsLightThroughTakesNoneInFullLight() {
        assertEquals(15, GenerationLight.column(70, 75, y -> 0));
        assertEquals(15, GenerationLight.column(73, 75, y -> y == 72 ? 1 : 0));
        assertEquals(12, GenerationLight.column(70, 75, y -> y == 72 ? 1 : 0));
    }

    @Test
    void waterTakesThreeAndStoneAll() {
        assertEquals(9, GenerationLight.column(61, 63, y -> 3));
        assertEquals(0, GenerationLight.column(40, 63, y -> y > 50 ? 15 : 0));
    }
}
