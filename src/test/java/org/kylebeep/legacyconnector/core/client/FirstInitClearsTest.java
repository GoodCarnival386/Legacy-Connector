package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which games emptied a screen's widgets before its first init: 1.13.2 to 1.19.2; the empty version is a modern mod or a 1.20.1 one. */
class FirstInitClearsTest {
    @Test
    void theVersionsWhoseGameEmptiedThem() {
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.18.2", "1.19.2"}) assertTrue(FirstInitClears.cleared(v), v);
        for (String v : new String[] {"", "1.20.1", "1.12.2", "1.7.10", "1.1", "1.21.1"}) assertFalse(FirstInitClears.cleared(v), v);
    }

    @Test
    void aScreenOfNoOldModKeepsItsWidgets() {
        assertFalse(FirstInitClears.of(FirstInitClearsTest.class));
    }
}
