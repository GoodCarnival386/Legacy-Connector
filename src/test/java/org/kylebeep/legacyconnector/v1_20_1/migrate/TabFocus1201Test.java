package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TabFocus1201Test {
    /** A mod screen that takes Tab forwards only. */
    public static class ModScreen {
        public boolean changeFocus(boolean forward) {
            return forward;
        }
    }

    public static class Plain {}

    @Test
    void theModsOwnChangeFocusAnswersTab() {
        var before = ShareTags1201.hosted;
        ShareTags1201.hosted = c -> true;
        try {
            assertEquals(Boolean.TRUE, TabFocus1201.asked(new ModScreen(), true));
            assertEquals(Boolean.FALSE, TabFocus1201.asked(new ModScreen(), false));
            assertNull(TabFocus1201.asked(new Plain(), true));
        } finally {
            ShareTags1201.hosted = before;
        }
    }
}
