package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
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

    @Test
    void anUnloadedChunkIsSaved() throws Exception {
        LevelChunk chunk = bare(LevelChunk.class);
        Field level = LevelChunk.class.getDeclaredField("level");
        level.setAccessible(true);
        level.set(chunk, bare(ServerLevel.class));
        var bus = BusBuilder.builder().build();
        bus.post(new ChunkEvent.Unload(chunk));
        assertFalse(chunk.isUnsaved(), "no old mod listens");
        UnchangedChunkSaves.listen(bus);
        bus.post(new ChunkEvent.Unload(chunk));
        assertTrue(chunk.isUnsaved());
    }

    @Test
    void theFirstChunkReadIsEnough() {
        ChunkLevelTag.data(new ChunkDataEvent.Load(null, new CompoundTag(), null));
        assertFalse(UnchangedChunkSaves.listening(), "1.17.1 saved changed chunks only");
        ChunkLevelTag.data1165(new ChunkDataEvent.Load(null, new CompoundTag(), null));
        assertTrue(UnchangedChunkSaves.listening());
    }

    @Test
    void aModOf1152Too() {
        ChunkLevelTag.dataTo1152(new ChunkDataEvent.Load(null, new CompoundTag(), null));
        assertTrue(UnchangedChunkSaves.listening());
    }
}
