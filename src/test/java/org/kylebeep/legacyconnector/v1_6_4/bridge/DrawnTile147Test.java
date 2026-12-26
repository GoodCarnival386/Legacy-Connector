package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/** An index past the sheet starts over at its first tile, as 1.4.7's {@code index & 15}, {@code index & 240} did; the indices ModLoader hands out do not. */
class DrawnTile147Test {
    @Test
    void anIndexPastTheSheetStartsOver() {
        String sheet = "/drawn/tiles.png";
        assertEquals(16, SpriteSheets147.drawnTile(sheet, 272));
        assertEquals(255, SpriteSheets147.drawnTile(sheet, 255));
        assertEquals(SpriteSheets147.spriteId(sheet, 18, true), SpriteSheets147.spriteId(sheet, 274, true));
    }

    @Test
    void aTileModLoaderHandedOutStays() {
        String sheet = "/drawn/more.png";
        int file = SpriteSheets147.override(sheet, "/drawn/extra.png"), animated = SpriteSheets147.uniqueIndex(sheet);
        assertEquals(file, SpriteSheets147.drawnTile(sheet, file));
        assertEquals(animated, SpriteSheets147.drawnTile(sheet, animated));
        assertNotEquals(SpriteSheets147.spriteId(sheet, animated & 255, true), SpriteSheets147.spriteId(sheet, animated, true));
        assertEquals((animated + 1) & 255, SpriteSheets147.drawnTile(sheet, animated + 1));
    }
}
