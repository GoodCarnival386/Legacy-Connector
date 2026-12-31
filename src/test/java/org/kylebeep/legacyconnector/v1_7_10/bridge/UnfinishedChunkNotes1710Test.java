package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.UnfinishedChunk;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyChunkGenerator;

/** A chunk that was begun on one visit and is finished on a later one: the mod gets back what it saved with it. */
class UnfinishedChunkNotes1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static final class Listener {
        private final List<String> read = new ArrayList<>();

        @legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void read(legacyconnector.v1_7_10.net.minecraftforge.event.world.ChunkDataEvent.Load e) {
            read.add(e.getChunk().xPosition + " " + e.getChunk().zPosition + " " + e.getData().getInteger("note") + " " + (e.world != null));
        }
    }

    private static List<String> read(net.minecraft.world.level.chunk.ChunkGenerator generator, ChunkStatus status) throws Exception {
        var listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            EventBridge1710.chunkRead(UnfinishedChunk.read(UnfinishedChunk.level(generator), status));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        return listener.read;
    }

    @Test
    void aChunkOfTheModsLandGivesTheModItsNote() throws Exception {
        var generator = Allocated.of(LegacyChunkGenerator.class);
        assertEquals(List.of("-2 3 7 true"), read(generator, ChunkStatus.NOISE), "its land is made");
        assertEquals(List.of("-2 3 7 true"), read(generator, ChunkStatus.FEATURES), "decorated");
    }

    /** What the save did not hand to the mods does not come to them either. */
    @Test
    void whereNothingWasSavedNothingIsRead() throws Exception {
        assertEquals(List.of(), read(Allocated.of(LegacyChunkGenerator.class), ChunkStatus.BIOMES), "before its land");
        assertEquals(List.of(), read(null, ChunkStatus.FEATURES), "the game's land");
    }
}
