package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import org.junit.jupiter.api.Test;

/** The verdict of the server self test's pack selection check: only {@code required} flips and the undo restores the record; anything else fails. */
class SilentFailurePackSelectionTest {

    private static final PackSelectionConfig BEFORE = new PackSelectionConfig(false, Pack.Position.TOP, false);

    @Test
    void aFlipOfRequiredAndItsUndoPass() {
        assertEquals(List.of(), SilentFailureChecks.packSelectionProblems(BEFORE, new PackSelectionConfig(true, Pack.Position.TOP, false), BEFORE));
    }

    @Test
    void anUnchangedRecordAWiderChangeOrAFailedUndoFail() {
        assertTrue(SilentFailureChecks.packSelectionProblems(BEFORE, BEFORE, BEFORE).get(0).contains("did not apply"));
        assertTrue(SilentFailureChecks.packSelectionProblems(BEFORE, new PackSelectionConfig(true, Pack.Position.BOTTOM, false), BEFORE).get(0)
                .contains("more than required"));
        PackSelectionConfig flipped = new PackSelectionConfig(true, Pack.Position.TOP, false);
        assertTrue(SilentFailureChecks.packSelectionProblems(BEFORE, flipped, flipped).get(0).contains("writing the old value back"));
    }
}
