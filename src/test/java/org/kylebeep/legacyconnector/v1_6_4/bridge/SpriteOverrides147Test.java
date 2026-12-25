package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class SpriteOverrides147Test {
    @Test
    void aFileAskedForAgainKeepsItsTile() {
        int leaves = SpriteSheets147.override("/terrain.png", "/crayfishmod/redleaves.png");
        int log = SpriteSheets147.override("/terrain.png", "/crayfishmod/redlog.png");
        assertNotEquals(leaves, log);
        for (int i = 0; i < 1000; i++) assertEquals(leaves, SpriteSheets147.override("terrain.png", "/crayfishmod/redleaves.png"));
        assertEquals(Math.max(leaves, log) + 1, SpriteSheets147.uniqueIndex("/terrain.png"));
        assertNotEquals(leaves, SpriteSheets147.spriteId("/terrain.png", log, true));
    }
}
