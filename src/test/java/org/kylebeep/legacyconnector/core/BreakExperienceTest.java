package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class BreakExperienceTest {
    @Test
    void aChangeHoldsForThatBlockInThatTickOnce() {
        var pos = new BlockPos(1, 2, 3);
        Object level = new Object();
        BreakExperience.note(level, pos, 10, 7);
        assertNull(BreakExperience.take(level, pos.above(), 10));
        assertNull(BreakExperience.take(level, pos, 11));
        assertEquals(7, BreakExperience.take(level, pos, 10));
        assertNull(BreakExperience.take(level, pos, 10));
    }
}
