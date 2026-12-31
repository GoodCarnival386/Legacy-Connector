package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.UnfinishedChunk;
import org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122;

/** A chunk that was begun on one visit and is finished on a later one: the mod gets back what it saved with it. */
class UnfinishedChunkNotes1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static final class Listener {
        private final List<String> read = new ArrayList<>();

        @legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void read(legacyconnector.v1_12_2.net.minecraftforge.event.world.ChunkDataEvent.Load e) {
            read.add(e.getChunk().x + " " + e.getChunk().z + " " + e.getData().getInteger("note") + " " + (e.getWorld() != null));
        }
    }

    private static List<String> read(net.minecraft.world.level.chunk.ChunkGenerator generator, ChunkStatus status) throws Exception {
        var listener = new Listener();
        MinecraftForge.EVENT_BUS.register(listener);
        try {
            WorldEvents1122.chunkRead(UnfinishedChunk.read(UnfinishedChunk.level(generator), status));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listener);
        }
        return listener.read;
    }

    @Test
    void aChunkOfTheModsLandGivesTheModItsNote() throws Exception {
        assertEquals(List.of("-2 3 7 true"), read(Allocated.of(LegacyChunkGenerator1122.class), ChunkStatus.NOISE));
    }

    @Test
    void aDecoratedChunkOfTheGamesLandGivesItToo() throws Exception {
        assertEquals(List.of("-2 3 7 true"), read(null, ChunkStatus.FEATURES));
    }

    /** The steps that follow still make it: a mod that finds no note would decorate it a second time. */
    @Test
    void aChunkThatIsNotDecoratedYetComesLater() throws Exception {
        assertEquals(List.of(), read(null, ChunkStatus.CARVERS), "the game's land");
        assertEquals(List.of(), read(Allocated.of(LegacyChunkGenerator1122.class), ChunkStatus.BIOMES), "before the mod's land");
    }
}
