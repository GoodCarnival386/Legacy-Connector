package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ResourceCompatNamesTest {
    @Test
    void assetNamesAreTheTranslatedJars() {
        assertEquals("assets/ic2/sounds/machines/electro_furnace/electrofurnaceloop.ogg",
                ResourceCompat.lowerAssets("assets/ic2/sounds/Machines/Electro Furnace/ElectroFurnaceLoop.ogg"));
        assertEquals("/assets/mod/a_b.txt", ResourceCompat.lowerAssets("/assets/mod/A B.txt"));
        assertNull(ResourceCompat.lowerAssets("assets/mod/plain_name.txt"));
        assertNull(ResourceCompat.lowerAssets("com/example/Some File.txt"));
    }

    /** Files of the old game by class path: the root names up to 1.5.2, assets/minecraft/ from 1.6 on (#721). */
    @Test
    void oldGameFilesAreFoundAtTheirLaterPlace() {
        assertEquals("font/glyph_sizes.bin", ResourceCompat.gamePath("/font/glyph_sizes.bin"));
        assertEquals("textures/font/unicode_page_1f.png", ResourceCompat.gamePath("/font/glyph_1F.png"));
        assertEquals("textures/font/unicode_page_00.png", ResourceCompat.gamePath("font/glyph_00.png"));
        assertEquals("textures/font/ascii.png", ResourceCompat.gamePath("/font/default.png"));
        assertEquals("texts/splashes.txt", ResourceCompat.gamePath("/title/splashes.txt"));
        assertEquals("font/glyph_sizes.bin", ResourceCompat.gamePath("/assets/minecraft/font/glyph_sizes.bin"));
        assertEquals("textures/font/unicode_page_00.png", ResourceCompat.gamePath("assets/minecraft/textures/font/unicode_page_00.png"));
        assertNull(ResourceCompat.gamePath("/assets/somemod/font/glyph_sizes.bin"));
        assertNull(ResourceCompat.gamePath("com/example/font/glyph_00.png"));
        assertNull(ResourceCompat.gamePath("/com/example/picture.png"));
        assertNull(ResourceCompat.gamePath("assets/minecraft/"));
    }

    @Test
    void aFileFromMemoryOpensAsAUrl() throws Exception {
        var url = ResourceCompat.bytesUrl("/font/glyph_sizes.bin", new byte[] {1, 2, 3});
        assertEquals("legacyconnector:/font/glyph_sizes.bin", url.toString());
        try (var in = url.openStream()) {
            org.junit.jupiter.api.Assertions.assertArrayEquals(new byte[] {1, 2, 3}, in.readAllBytes());
        }
    }
}
