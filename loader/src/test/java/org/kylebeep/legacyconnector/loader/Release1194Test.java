package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 1.19.3 and 1.19.4 jars are recognised as releases of their own; everything that also covers 1.19.2 or 1.20.1 stays what it was. */
class Release1194Test {
    /** A range open towards 1.20.1 or back to 1.19 names no release: the SRG ids and the file name do. */
    @Test
    void anOpenRangeIsDecidedByTheNames() {
        java.util.function.Function<String, java.util.Set<String>> tables = r -> switch (r) {
            case "1.19.3", "1.19.4" -> java.util.Set.of("m_1_", "m_2_", "m_3_");
            default -> java.util.Set.of("m_3_");
        };
        var old = java.util.Set.of("m_1_", "m_2_");
        // two ids 1.20.1 does not have
        assertEquals("1.19.3", SrgIdVersion.pick(old, LegacyVersion.V1_20_1, "[1.19.3,)", 44, null, null, false, tables));
        assertEquals("1.19.4", SrgIdVersion.pick(old, LegacyVersion.V1_20_1, "[1.19.4,)", 45, null, null, false, tables));
        // read as 1.19.2 by its ids, but the file or the folder names the release
        assertEquals("1.19.4", SrgIdVersion.pick(old, LegacyVersion.V1_19_2, "[1.19,)", 41, "1.19.4", null, false, tables));
        assertEquals("1.19.3", SrgIdVersion.pick(old, LegacyVersion.V1_19_2, "[1.19,1.20)", 41, null, "1.19.3", false, tables));
        // or its classes use what 1.19.3 added
        assertEquals("1.19.3", SrgIdVersion.pick(old, LegacyVersion.V1_19_2, "[1.19,)", 41, null, null, true, tables));
        // a plain 1.19.2 jar and a 1.20.1 jar stay what they are
        assertNull(SrgIdVersion.pick(old, LegacyVersion.V1_19_2, "[1.19,)", 41, null, null, false, tables));
        assertNull(SrgIdVersion.pick(java.util.Set.of("m_3_"), LegacyVersion.V1_20_1, "[1.19,)", 41, null, null, false, tables));
        // a range that does not hold the release, and a Forge newer than it
        assertNull(SrgIdVersion.pick(old, LegacyVersion.V1_20_1, "[1.20,)", 46, "1.19.3", null, false, tables));
        assertNull(SrgIdVersion.pick(old, LegacyVersion.V1_19_2, "[1.19,1.19.2]", 41, "1.19.3", null, false, tables));
    }

    @Test
    void theReleaseIsReadFromTheRange() {
        assertEquals("1.19.4", Mc1192Jars.laterRelease("[1.19.4]", 45));
        assertEquals("1.19.4", Mc1192Jars.laterRelease("[1.19.4,1.20)", 45));
        assertEquals("1.19.3", Mc1192Jars.laterRelease("[1.19.3]", 44));
        assertEquals("1.19.3", Mc1192Jars.laterRelease("[1.19.3,1.20)", 44));
        assertEquals("1.19.3", Mc1192Jars.laterRelease("1.19.3", -1));
        assertEquals("1.19.4", Mc1192Jars.laterRelease(null, 45));
        assertNull(Mc1192Jars.laterRelease("[1.19,1.20)", 41));
        assertNull(Mc1192Jars.laterRelease("[1.19.4,1.21)", 45));
        assertNull(Mc1192Jars.laterRelease("[1.20.1]", 47));
        assertNull(Mc1192Jars.laterRelease(null, 47));
    }
}
