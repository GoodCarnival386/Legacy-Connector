package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An unchanged chunk is saved when it is unloaded once an old mod keeps data in chunks, from the first chunk such a mod reads. */
class UnchangedChunkSavesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    @AfterEach
    void forget() {
        UnchangedChunkSaves.forget();
    }

    @SuppressWarnings("unchecked")
    private static <T> T bare(Class<T> type) throws Exception {
        Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return (T) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type);
    }

    /** The event asks its chunk for the level: one that has none. */
    static ChunkDataEvent.Load loading(CompoundTag data) throws Exception {
        return new ChunkDataEvent.Load(bare(ProtoChunk.class), data, null);
    }

    @Test
    void anUnloadedChunkIsSaved() throws Exception {
        LevelChunk chunk = bare(LevelChunk.class);
        Field level = LevelChunk.class.getDeclaredField("level");
        level.setAccessible(true);
        level.set(chunk, bare(ServerLevel.class));
        UnchangedChunkSaves.unloading(chunk);
        assertFalse(chunk.isUnsaved(), "no old mod listens");
        UnchangedChunkSaves.listen();
        UnchangedChunkSaves.unloading(chunk);
        assertTrue(chunk.isUnsaved());
    }

    /** Else a mod that marks its chunk while it is saved has it saved once more, after the unload and without the mod's data. */
    @Test
    void aMarkMadeInTheSavingEventIsGoneAfterIt() throws Exception {
        LevelChunk chunk = bare(LevelChunk.class);
        boolean[] seen = {false};
        UnchangedChunkSaves.saving(chunk, () -> {
            chunk.setUnsaved(true);
            seen[0] = chunk.isUnsaved();
        });
        assertTrue(seen[0], "the event ran");
        assertFalse(chunk.isUnsaved());
        assertThrows(IllegalStateException.class, () -> UnchangedChunkSaves.saving(chunk, () -> {
            chunk.setUnsaved(true);
            throw new IllegalStateException();
        }));
        assertFalse(chunk.isUnsaved());
        chunk.setUnsaved(true);
        UnchangedChunkSaves.saving(chunk, () -> {});
        assertTrue(chunk.isUnsaved(), "a chunk that was changed before stays so");
    }

    @Test
    void theFirstChunkReadIsEnough() throws Exception {
        ChunkLevelTag.data(loading(new CompoundTag()));
        assertFalse(UnchangedChunkSaves.listening(), "1.17.1 saved changed chunks only");
        ChunkLevelTag.data1165(loading(new CompoundTag()));
        assertTrue(UnchangedChunkSaves.listening());
    }

    @Test
    void aModOf1152Too() throws Exception {
        ChunkLevelTag.dataTo1152(loading(new CompoundTag()));
        assertTrue(UnchangedChunkSaves.listening());
    }
}
