package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DescriptionRemeshTest {
    @Test
    void theFirstPacketIsDrawnAtOnceWhateverTheWorldsTime() {
        for (long time : new long[] {0, 5, 1_000_000}) assertTrue(new DescriptionRemesh.Limit().now(time), "world time " + time);
    }

    @Test
    void manyPacketsWaitForTheEndOfTheSecond() {
        var limit = new DescriptionRemesh.Limit();
        for (int i = 0; i < 4; i++) assertTrue(limit.now(100 + i));
        assertFalse(limit.now(104));
        assertFalse(limit.over(119));
        assertTrue(limit.over(120));
        assertTrue(limit.now(120));
        assertTrue(limit.now(3), "a clock set back does not stop it");
    }
}
