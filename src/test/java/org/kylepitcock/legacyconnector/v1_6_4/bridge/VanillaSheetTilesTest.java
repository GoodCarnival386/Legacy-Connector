package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which mods draw the two vanilla sheets by tile position, and which tile a position is. */
class VanillaSheetTilesTest {
    @Test
    void bothSheetsAreKnownByPath() {
        assertTrue(Textures152.isVanillaSheet("/terrain.png"));
        assertTrue(Textures152.isVanillaSheet("/gui/items.png"));
        assertTrue(Textures152.isVanillaSheet("gui/items.png"));
        assertFalse(Textures152.isVanillaSheet("/gui/gui.png"));
        assertFalse(Textures152.isVanillaSheet("/mymod/gui/items.png"));
        assertFalse(Textures152.isVanillaSheet(null));
    }

    @Test
    void iconPositionsOf152AreLeftAlone() {
        for (String old : new String[] {"1.4.7", "1.3.2", "1.2.5", "1.1", "1.0", ""}) assertTrue(Textures152.drawsSheetTiles(old), old);
        for (String atlas : new String[] {"1.5.2", "1.6.4", "1.7.2", "1.7.10"}) assertFalse(Textures152.drawsSheetTiles(atlas), atlas);
    }

    @Test
    void positionsNameTheirTile() {
        // the rocket of 1.4.6: tile 201, column 9 of row 12
        assertEquals(201, SpriteSheets147.tileAt("/gui/items.png", (9 * 16 + 8) / 256.0, (12 * 16 + 8) / 256.0));
        assertEquals(0, SpriteSheets147.tileAt("/gui/items.png", -0.1, -0.1));
        assertEquals(255, SpriteSheets147.tileAt("/gui/items.png", 1.2, 1.2));
    }

    @Test
    void virtualTilesOfOverridesAreFoundBelowTheImage() {
        String sheet = "/tilestest/items.png";
        SpriteSheets147.override(sheet, "/tilestest/own.png", 261);
        assertEquals(261, SpriteSheets147.tileAt(sheet, (5 * 16 + 8) / 256.0, (16 * 16 + 8) / 256.0));
        assertEquals(246, SpriteSheets147.tileAt(sheet, (6 * 16 + 8) / 256.0, (16 * 16 + 8) / 256.0));
    }
}
