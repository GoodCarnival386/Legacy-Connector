package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A hosted mod's listener that throws while a chunk is read costs neither the chunk nor what the mods keep in it. */
class ChunkReadGuardTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static LevelChunk chunk() throws Exception {
        LevelChunk chunk = Allocated.of(LevelChunk.class);
        Allocated.set(chunk, ChunkAccess.class, "chunkPos", new ChunkPos(2, 3));
        return chunk;
    }

    private static <T extends Throwable> T in(String module, T thrown) {
        thrown.setStackTrace(new StackTraceElement[] {new StackTraceElement("java.util.HashMap", "get", "HashMap.java", 1),
                new StackTraceElement("TRANSFORMER", module, "1", "mod.Listener", "onLoad", "Listener.java", 1),
                new StackTraceElement("TRANSFORMER", "minecraft", "1", "net.minecraft.world.level.chunk.storage.ChunkSerializer", "read", "ChunkSerializer.java", 1),
                new StackTraceElement("TRANSFORMER", "oldmod", "1", "mod.Asks", "forTheChunk", "Asks.java", 1)});
        return thrown;
    }

    private static CompoundTag tag(Integer pipes, Integer mana) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("xPos", 2);
        if (pipes != null) tag.putInt("pipes", pipes);
        if (mana != null) tag.putInt("mana", mana);
        return tag;
    }

    private static void read(LevelChunk chunk, CompoundTag saved, Runnable listeners) {
        ChunkReadGuard.post(new ChunkDataEvent.Load(chunk, saved, ChunkType.LEVELCHUNK), listeners, "oldmod"::equals);
    }

    private static CompoundTag written(LevelChunk chunk, CompoundTag data) {
        ChunkReadGuard.write(chunk, data);
        return data;
    }

    @Test
    void theChunkIsUsedAndTheDataStaysUntilTheModHasNew() throws Exception {
        LevelChunk chunk = chunk();
        CompoundTag saved = tag(5, 7);
        read(chunk, saved, () -> {
            saved.remove("pipes"); // taken out before it failed
            throw in("oldmod", new IllegalStateException("cannot read"));
        });
        assertEquals(tag(5, 7), written(chunk, tag(0, null)), "the mod's empty start does not replace it");
        assertEquals(tag(5, 7), written(chunk, tag(0, null)));
        assertEquals(tag(1, 7), written(chunk, tag(1, null)), "what the mod holds since then counts");
        assertEquals(tag(0, 7), written(chunk, tag(0, null)), "for good");
    }

    /** An error stopped the server at every visit of the place. */
    @Test
    void aClassThatDoesNotLinkIsNoReasonToStop() throws Exception {
        LevelChunk chunk = chunk();
        read(chunk, tag(5, null), () -> {
            throw in("oldmod", new NoSuchMethodError("gone"));
        });
        assertEquals(tag(5, null), written(chunk, tag(null, null)));
    }

    @Test
    void whatTheGameWritesIsNotKept() throws Exception {
        LevelChunk chunk = chunk();
        CompoundTag saved = tag(5, null);
        saved.putBoolean("isLightOn", true);
        read(chunk, saved, () -> {
            throw in("oldmod", new IllegalStateException());
        });
        assertFalse(written(chunk, tag(null, null)).contains("isLightOn"));
    }

    /** Another mod's failure is the game's to handle, also when a hosted mod asked for the chunk. */
    @Test
    void anotherModsFailureGoesOn() throws Exception {
        LevelChunk chunk = chunk();
        var thrown = in("newmod", new IllegalStateException());
        assertTrue(thrown == assertThrows(IllegalStateException.class, () -> read(chunk, tag(5, null), () -> {
            throw thrown;
        })));
        assertEquals(tag(null, null), written(chunk, tag(null, null)));
    }

    @Test
    void withoutAFailureNothingIsKept() throws Exception {
        LevelChunk chunk = chunk();
        read(chunk, tag(5, 7), () -> {});
        assertEquals(tag(null, null), written(chunk, tag(null, null)));
    }
}
