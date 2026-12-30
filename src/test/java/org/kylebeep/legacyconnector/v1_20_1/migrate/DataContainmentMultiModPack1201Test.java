package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** NeoForge names the pack of a file with two mods "mod/a,b": it is a translated mods' pack too. */
class DataContainmentMultiModPack1201Test {
    @Test
    void thePackOfAFileWithSeveralModsIsLegacy() throws Exception {
        var cache = DataContainment1201.class.getDeclaredField("legacyPacks");
        cache.setAccessible(true);
        Object before = cache.get(null);
        try {
            cache.set(null, Set.of("midnight"));
            assertTrue(DataContainment1201.legacyPack("mod/midnight"));
            assertTrue(DataContainment1201.legacyPack("mod/extra,midnight"));
            assertFalse(DataContainment1201.legacyPack("mod/extra,other"));
        } finally {
            cache.set(null, before);
        }
    }
}
