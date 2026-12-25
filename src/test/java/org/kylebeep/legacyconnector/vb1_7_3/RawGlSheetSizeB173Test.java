package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The size of a texture that is not the mod's own GL texture: Beta answered the sheet's, the layer 0. */
class RawGlSheetSizeB173Test {
    @Test
    void theGamesSheetsAre256() {
        assertArrayEquals(new int[] {256, 256}, RawGlB173.sizeOf("/terrain.png"));
        assertArrayEquals(new int[] {256, 256}, RawGlB173.sizeOf("/gui/items.png"));
        assertNull(RawGlB173.sizeOf("/no/such/file.png"));
        assertNull(RawGlB173.sizeOf(null));
    }

    @Test
    void aTextureOfTheModsOwnKeepsItsSize() {
        int name = RawGlB173.genTexture();
        RawGlB173.bind(name);
        RawGlB173.texImage(0, 32, 64, 0x1908, null, null);
        assertEquals(32, RawGlB173.levelParameter(0, 4096));
        assertEquals(64, RawGlB173.levelParameter(0, 4097));
        RawGlB173.deleteTexture(name);
    }
}
