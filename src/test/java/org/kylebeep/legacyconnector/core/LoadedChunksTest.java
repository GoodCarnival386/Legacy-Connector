package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod that keeps a chunk object (energy nets, map mods) can see that the chunk went away. */
class LoadedChunksTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aChunkThatWasUnloadedSaysSo() throws Exception {
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var chunk = (LevelChunk) ((sun.misc.Unsafe) field.get(null)).allocateInstance(LevelChunk.class);
        chunk.loaded = true;
        assertTrue(LoadedChunks.loaded(null, chunk));
        chunk.loaded = false;
        assertFalse(LoadedChunks.loaded(null, chunk));
        assertFalse(LoadedChunks.loaded(null, null));
    }

    @Test
    void aChunkOutsideTheWorldIsLoadedWhenSomethingLoadsIt() {
        var own = new Chunk(null, 1, 2);
        assertFalse(Chunk.mcc$get$isChunkLoaded(own));
        own.onChunkLoad();
        assertTrue(Chunk.mcc$get$isChunkLoaded(own));
        own.onChunkUnload();
        assertFalse(Chunk.mcc$get$isChunkLoaded(own));
        Chunk.mcc$set$isChunkLoaded(own, true);
        assertTrue(Chunk.mcc$get$isChunkLoaded(own));
        assertFalse(Chunk.mcc$get$isChunkLoaded(new EmptyChunk(null, 1, 2)), "the stand-in for a chunk that is not there");
    }
}
