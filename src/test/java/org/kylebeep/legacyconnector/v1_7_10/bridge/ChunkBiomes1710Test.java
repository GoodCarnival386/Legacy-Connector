package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A brush that sets one column after the other writes a 4x4 cell once and sends a chunk once a tick. */
class ChunkBiomes1710Test {
    @Test
    void aCellIsWrittenOnlyWhenSomeHeightOfItDiffers() {
        String[] cells = new String[16];
        assertTrue(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> "plains"), "nothing to change");
        cells[1 << 2 | 2] = "swamp"; // z 1, x 2
        assertFalse(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> "plains"));
        assertTrue(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> x == 2 && z == 1 ? "swamp" : "plains"), "the other cells do not count");
        assertFalse(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> x == 1 && z == 2 ? "swamp" : "plains"), "x and z are not mixed up");
        assertFalse(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> y == -16 ? "cave" : "swamp"), "lowest height");
        assertFalse(ChunkBiomes1710.present(cells, -16, 79, (x, y, z) -> y == 79 ? "cave" : "swamp"), "highest height");
    }

    @Test
    void aChunkIsSentOnceATick() {
        var changed = new ChunkBiomes1710.PerTick<String, String>();
        for (int i = 0; i < 16; i++) changed.add("overworld", "a");
        changed.add("overworld", "b");
        changed.add("overworld", "a");
        changed.add("nether", "a");
        var taken = changed.take();
        assertEquals(List.of("a", "b"), List.copyOf(taken.get("overworld")));
        assertEquals(List.of("a"), List.copyOf(taken.get("nether")));
        assertTrue(changed.take().isEmpty(), "taken once");
        changed.add("overworld", "a");
        assertEquals(1, changed.take().size(), "a later change is sent again");
    }

    @Test
    void aClosedLevelIsForgotten() {
        var changed = new ChunkBiomes1710.PerTick<String, String>();
        changed.add("overworld", "a");
        changed.add("nether", "a");
        changed.drop("overworld");
        assertEquals(java.util.Set.of("nether"), changed.take().keySet());
    }
}
