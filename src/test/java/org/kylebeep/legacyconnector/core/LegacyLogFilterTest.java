package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** NeoForge's line for a refused client class is dropped only after the log has said which mod asks for that class. */
class LegacyLogFilterTest {
    @Test
    void onlyAnExplainedClassIsQuiet() {
        String cleaner = "net.neoforged.fml.common.asm.RuntimeDistCleaner";
        String line = "Attempted to load class net/minecraft/client/FilterTest for invalid dist DEDICATED_SERVER";
        assertFalse(LegacyLogFilter.repeats(cleaner, line));
        LegacyLogFilter.explained("net.minecraft.client.FilterTest");
        assertTrue(LegacyLogFilter.repeats(cleaner, line));
        assertFalse(LegacyLogFilter.repeats(cleaner, line.replace("FilterTest", "Other")));
        assertFalse(LegacyLogFilter.repeats("some.Mod", line));
    }
}
