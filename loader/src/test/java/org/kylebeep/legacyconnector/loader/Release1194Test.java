package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** 1.19.3 and 1.19.4 jars are recognised as releases of their own; everything that also covers 1.19.2 or 1.20.1 stays what it was. */
class Release1194Test {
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
