package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The mods translated in place are ordinary mods of the game's list: a crash report counts and lists them with the others (#768). */
class LegacyCrashInfoTest {
    @Test
    void theModsOfBothLoadersAreListedWithTheirVersion() {
        assertEquals(List.of(new LegacyCrashInfo.InPlace("added", "1.20.1"), new LegacyCrashInfo.InPlace("old", "1.16.5"), new LegacyCrashInfo.InPlace("woven", "Fabric")),
                LegacyCrashInfo.inPlace("old,added", "old=1.16.5", "woven,added"));
        assertEquals(List.of(), LegacyCrashInfo.inPlace("", "", ""));
    }

    @Test
    void theHeaderSaysNoModsOnlyWhenThereAreNone() {
        assertEquals("Legacy Connector is installed (no legacy mods loaded).", LegacyCrashInfo.header(0));
        assertTrue(LegacyCrashInfo.header(2).startsWith("Legacy Connector is running 2 translated legacy mod(s)."));
    }
}
