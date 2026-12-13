package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OreSpreadTest {
    @BeforeEach
    void fresh() {
        OreSpread.reset();
    }

    @Test
    void veinsStartingAtOrAboveSeaLevelStayWhereTheyAre() {
        for (int i = 0; i < 200; i++) assertTrue(OreSpread.decide(i * 7, 64 + i % 80, i * 3), "y>=64 is natural");
    }

    @Test
    void lowVeinsSplitAboutEvenlyBetweenOwnHeightAndTheBottom() {
        int natural = 0, n = 4000;
        for (int i = 0; i < n; i++) if (OreSpread.decide(i * 5 - 900, i % 64, i * 11)) natural++;
        assertTrue(natural > n * 0.45 && natural < n * 0.55, "natural share " + natural + "/" + n);
    }

    @Test
    void everyLegacyHeightBelow64CanLandInBothHalves() {
        // each of the 64 legacy layers has veins that stay (modern 0..63) and veins that move down (modern -64..-1): no band stays empty
        boolean[] stays = new boolean[64], moves = new boolean[64];
        for (int i = 0; i < 20000; i++) {
            int y = i % 64;
            if (OreSpread.decide(i, y, i * 31)) stays[y] = true;
            else moves[y] = true;
        }
        for (int y = 0; y < 64; y++) assertTrue(stays[y] && moves[y], "layer " + y);
    }

    @Test
    void aVeinMovesAsAWholeAndDecidesByItsFirstBlock() {
        // find a low vein origin that moves down and one that stays
        int[] down = null, up = null;
        for (int i = 0; i < 200 && (down == null || up == null); i++) {
            if (OreSpread.decide(i, 30, i)) up = up == null ? new int[] {i, 30, i} : up;
            else down = down == null ? new int[] {i, 30, i} : down;
        }
        for (int[] origin : new int[][] {down, up}) {
            OreSpread.reset();
            boolean first = OreSpread.natural(origin[0], origin[1], origin[2]);
            // the rest of the vein, also above y=64 and 8 blocks away, follows its origin
            assertEquals(first, OreSpread.natural(origin[0] + 5, origin[1] + 5, origin[2] - 4));
            assertEquals(first, OreSpread.natural(origin[0] + 3, origin[1] - 6, origin[2] + 8));
        }
    }

    @Test
    void aVeinStartingHighIsNaturalWholeEvenWhereItReachesDown() {
        OreSpread.reset();
        assertTrue(OreSpread.natural(100, 70, 100));
        assertTrue(OreSpread.natural(103, 62, 98), "its lower part follows the origin");
    }

    @Test
    void passesAgreeAndPartitionIsExact() {
        for (boolean natural : new boolean[] {true, false}) {
            // an ore of the vein is refused by exactly one pass
            assertTrue(OreSpread.refuse(true, false, true, natural) != OreSpread.refuse(true, false, false, natural));
            // everything else: only the normal pass keeps it
            assertTrue(OreSpread.refuse(false, false, true, natural));
            assertFalse(OreSpread.refuse(false, false, false, natural));
            // the bedrock floor is the shifted pass's, whatever the vein decided
            assertFalse(OreSpread.refuse(true, true, true, natural));
            assertTrue(OreSpread.refuse(true, true, false, natural));
        }
        assertFalse(OreSpread.refuse(true, false, false, true), "a staying vein is written by the normal pass");
        assertFalse(OreSpread.refuse(true, false, true, false), "a moved vein is written by the shifted pass");
    }
}
