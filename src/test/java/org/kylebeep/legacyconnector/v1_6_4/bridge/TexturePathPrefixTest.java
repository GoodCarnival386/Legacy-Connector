package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The sampling prefixes of 1.5.2's texture paths are no part of the file's name (#310: a gun's crosshair drew the missing texture). */
class TexturePathPrefixTest {
    @Test
    void thePrefixesAreCutOff() {
        assertEquals("/mod/overlay/left.png", Textures152.file("%blur%/mod/overlay/left.png"));
        assertEquals("/mod/a.png", Textures152.file("%clamp%%blur%/mod/a.png"));
        assertEquals("/mod/%blur%.png", Textures152.file("/mod/%blur%.png"));
        assertEquals("%other%/a.png", Textures152.file("%other%/a.png"));
        assertNull(Textures152.file(null));
    }

    @Test
    void theLocationIsTheOneOfThePlainPath() {
        assertEquals(Textures152.location("/mod/overlay/left.png").toString(), Textures152.location("%blur%/mod/overlay/left.png").toString());
    }
}
