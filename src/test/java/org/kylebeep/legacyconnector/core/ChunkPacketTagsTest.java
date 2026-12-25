package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Block entities of 1.13.2 to 1.17.1 mods get the data of a chunk packet when the chunk is in the level, as in their game. */
class ChunkPacketTagsTest {
    private final List<String> log = new ArrayList<>();

    private void read(Object blockEntity, Runnable read) {
        ChunkPacketTags.read(blockEntity, type -> type == StringBuilder.class, () -> !blockEntity.toString().equals("gone"), read);
    }

    @Test
    void anOldModsDataWaitsForTheChunk() {
        ChunkPacketTags.around(() -> {
            read(new StringBuilder("old"), () -> log.add("old"));
            read("modern", () -> log.add("modern"));
            read(new StringBuilder("bad"), () -> {
                throw new IllegalArgumentException("a mod's own failure");
            });
            read(new StringBuilder("gone"), () -> log.add("gone"));
            read(new StringBuilder("last"), () -> log.add("last"));
            log.add("chunk stored");
        });
        assertEquals(List.of("modern", "chunk stored", "old", "last"), log);
    }

    @Test
    void outsideAChunkPacketNothingWaits() {
        read(new StringBuilder("old"), () -> log.add("old"));
        assertEquals(List.of("old"), log);
    }

    @Test
    void whichGamesStoredTheChunkFirst() {
        assertTrue(ChunkPacketTags.chunkFirst("1.13.2"));
        assertTrue(ChunkPacketTags.chunkFirst("1.17.1"));
        assertFalse(ChunkPacketTags.chunkFirst("1.18.2"));
        assertFalse(ChunkPacketTags.chunkFirst(null));
    }
}
