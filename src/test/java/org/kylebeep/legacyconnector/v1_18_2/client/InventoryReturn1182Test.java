package org.kylebeep.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which versions' clients clicked in a window that was not the open one. */
class InventoryReturn1182Test {
    @Test
    void until1182() {
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2"}) assertTrue(InventoryReturn1182.clicksAnyWindow(v), v);
        for (String v : new String[] {"1.19.2", "1.20.1"}) assertFalse(InventoryReturn1182.clicksAnyWindow(v), v);
    }
}
