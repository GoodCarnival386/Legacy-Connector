package org.kylebeep.legacyconnector.loader.compat;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NativeMaps1122Test {
    @Test
    void thePlayerIsToldWhereTheModernBuildIs() {
        assertTrue(NativeMaps1122.note("xaerominimap", "Xaero's Minimap").endsWith("https://modrinth.com/mod/xaeros-minimap"));
        assertTrue(NativeMaps1122.note("xaeroworldmap", "Xaero's World Map").endsWith("https://modrinth.com/mod/xaeros-world-map"));
        assertNull(NativeMaps1122.note("xaerolib", "XaeroLib"));
    }
}
