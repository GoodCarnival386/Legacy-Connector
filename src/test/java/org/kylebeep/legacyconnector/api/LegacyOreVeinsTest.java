package org.kylebeep.legacyconnector.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.OreSpread;

class LegacyOreVeinsTest {
    @AfterEach
    void layersOwn() {
        LegacyOreVeins.sinkBy(null);
        OreSpread.reset();
    }

    /** The choice as it was before there was a rule to hand in, written out: worlds made without an addon must not change by a vein. */
    private static int before(int x, int y, int z, int deepPasses) {
        if (y >= 64 || deepPasses <= 0) return 0;
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return Integer.remainderUnsigned(h, deepPasses + 1);
    }

    private static void everyVeinIsWhereItWas() {
        for (int passes = 0; passes < 9; passes++) {
            for (int i = 0; i < 40_000; i++) {
                int x = i * 131 - 2_600_000, y = i % 140 - 6, z = 1_900_000 - i * 97;
                assertEquals(before(x, y, z, passes), OreSpread.decide(x, y, z, passes), x + " " + y + " " + z + " of " + passes);
            }
        }
    }

    @Test
    void withoutARuleEveryVeinIsWhereItWas() {
        everyVeinIsWhereItWas();
        LegacyOreVeins.sinkBy((y, choices, roll) -> 1);
        LegacyOreVeins.sinkBy(null);
        everyVeinIsWhereItWas();
    }

    @Test
    void aRuleDecidesForVeinsBelowSeaLevelOnly() {
        LegacyOreVeins.sinkBy((y, choices, roll) -> {
            assertTrue(y < 64 && choices == 5 && roll >= 0 && roll < 1, y + " " + choices + " " + roll);
            return y < 32 ? choices - 1 : roll < 0.25 ? 1 : 2;
        });
        int[] kept = new int[5];
        for (int i = 0; i < 60_000; i++) {
            int y = i % 90, pass = OreSpread.decide(i * 7 - 90_000, y, i * 13, 4);
            if (y >= 64) assertEquals(0, pass);
            else if (y < 32) assertEquals(4, pass);
            else kept[pass]++;
        }
        assertEquals(0, kept[0] + kept[3] + kept[4]);
        assertEquals(0.25, kept[1] / (double) (kept[1] + kept[2]), 0.02, "the roll is even");
    }

    @Test
    void aBadAnswerLeavesTheVeinToTheLayer() {
        for (LegacyOreVeins.VeinDepth bad : new LegacyOreVeins.VeinDepth[] {(y, choices, roll) -> -1, (y, choices, roll) -> choices, (y, choices, roll) -> {
            throw new IllegalStateException("addon");
        }}) {
            LegacyOreVeins.sinkBy(bad);
            everyVeinIsWhereItWas();
        }
    }

    /** All passes of a generator are told the same: a vein is made once, whatever the rule says. */
    @Test
    void aVeinIsStillKeptByOnePass() {
        LegacyOreVeins.sinkBy((y, choices, roll) -> (int) (roll * roll * choices));
        int passes = OreSpread.deepPasses(-64), deep = 0;
        assertNotEquals(0, passes);
        for (int i = 0; i < 2_000; i++) {
            int kept = 0;
            for (int k = -1; k < passes; k++) {
                OreSpread.reset();
                if (OreSpread.farOreOfOtherPass(i * 37, i % 100, i * 53, k < 0 ? 0 : OreSpread.bottomOfPass(-64, k), -64)) continue;
                kept++;
                if (k >= 0) deep++;
            }
            assertEquals(1, kept);
        }
        assertTrue(deep > 0);
    }
}
