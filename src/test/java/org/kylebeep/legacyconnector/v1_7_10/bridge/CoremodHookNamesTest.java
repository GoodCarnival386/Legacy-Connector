package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A hook named after the SRG id of the method it hooks is found under the readable name the loader gave it. */
class CoremodHookNamesTest {
    public static class Hooks {
        public static float getStrVsBlock(Object pickaxe, Object stack, Object block) {
            return 8;
        }
    }

    public static class KeptItsName {
        public static float func_150893_a(Object pickaxe, Object stack, Object block) {
            return 6;
        }
    }

    @Test
    void theReadableNameStandsForTheListedOne() {
        var found = CoremodSites.translated(Hooks.class, "func_150893_a");
        assertEquals(1, found.size());
        assertEquals("getStrVsBlock", found.get(0).sig().name());
    }

    @Test
    void aMethodThatKeptItsNameIsTakenFirst() {
        assertEquals("func_150893_a", CoremodSites.translated(KeptItsName.class, "func_150893_a").get(0).sig().name());
        assertTrue(CoremodSites.translated(KeptItsName.class, "func_1_a").isEmpty());
    }
}
