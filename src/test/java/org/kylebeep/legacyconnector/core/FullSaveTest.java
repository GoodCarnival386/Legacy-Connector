package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A save an old mod asks for writes every changed chunk at once; the game's own passes over one it wrote in the last ten seconds. */
class FullSaveTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Saving extends ServerLevel {
        /** The chunk still waits when the save comes to it. */
        Boolean waits;

        private Saving() {
            super(null, null, null, null, null, null, null, false, 0, null, false, null);
        }

        @Override
        public long getSeed() { // the real one asks the server
            return 0;
        }

        @Override
        public void save(net.minecraft.util.ProgressListener progress, boolean flush, boolean skip) {
            waits = getChunkSource().chunkMap.chunkSaveCooldowns.containsKey(5L);
        }
    }

    private static Saving level() throws ReflectiveOperationException {
        var level = Allocated.of(Saving.class);
        var chunks = Allocated.of(ServerChunkCache.class);
        var map = Allocated.of(ChunkMap.class);
        Long2LongMap waiting = new Long2LongOpenHashMap();
        waiting.put(5L, Long.MAX_VALUE);
        Allocated.set(map, ChunkMap.class, "chunkSaveCooldowns", waiting);
        Allocated.set(chunks, ServerChunkCache.class, "chunkMap", map);
        Allocated.set(level, ServerLevel.class, "chunkSource", chunks);
        return level;
    }

    @Test
    void noChunkWaits() throws Exception {
        var level = level();
        UnchangedChunkSaves.beforeFullSave(level);
        assertTrue(level.getChunkSource().chunkMap.chunkSaveCooldowns.isEmpty());
    }

    @Test
    void savingSwitchedOffLeavesThemAlone() throws Exception {
        var level = level();
        level.noSave = true;
        UnchangedChunkSaves.beforeFullSave(level);
        assertEquals(1, level.getChunkSource().chunkMap.chunkSaveCooldowns.size());
    }

    @Test
    void aWorldsSaveComesAfterIt() throws Exception {
        var level = level();
        new legacyconnector.v1_12_2.net.minecraft.world.WorldServer(level) {}.saveAllChunks(true, null);
        assertEquals(false, level.waits);
        level = level();
        level.noSave = true;
        new legacyconnector.v1_12_2.net.minecraft.world.WorldServer(level) {}.saveAllChunks(true, null);
        assertNull(level.waits, "saving is switched off");
    }
}
