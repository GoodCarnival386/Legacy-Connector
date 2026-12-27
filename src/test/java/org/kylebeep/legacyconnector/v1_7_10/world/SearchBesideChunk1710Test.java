package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.function.Function;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenStructure;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.ChunkInTheMaking;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * A structure search on the server thread has its generator to itself. What it asks of a chunk that is still being made must not wait for that chunk, whose
 * worker may stand before the same generator: neither would ever go on.
 */
class SearchBesideChunk1710Test {
    private ChunkInTheMaking chunks;
    private World world;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void aWorldInTheMaking() throws Exception {
        chunks = ChunkInTheMaking.of(Biomes.OCEAN);
        world = new WorldServer(chunks.level) {};
        chunks.level.legacyconnector$setSlot1710(world);
    }

    /** Looks at the world on the server thread before it decides; a worker's layout has nothing to look at. */
    private class Looking extends MapGenStructure {
        final Function<World, Object> look;
        Object seen;

        Looking(Function<World, Object> look) {
            this.look = look;
        }

        @Override
        public String getStructureName() {
            return "Looking";
        }

        @Override
        public boolean canSpawnStructureAtCoords(int x, int z) {
            if (chunks.level.getServer().isSameThread()) seen = look.apply(world);
            return false;
        }

        @Override
        public StructureStart getStructureStart(int x, int z) {
            throw new AssertionError("nothing starts here");
        }
    }

    private Object seenBySearch(Function<World, Object> look) throws Exception {
        var generator = new Looking(look);
        chunks.work = () -> generator.mcc$startAt(world, 3, 4);
        chunks.onServerThread(() -> World.mcc$loadingReads(() -> assertNull(generator.getNearestInstance(world, 8, 64, 8))));
        return generator.seen;
    }

    @Test
    void theBiomeIsTheGenerators() throws Exception {
        assertSame(BiomeGenBase.ocean, seenBySearch(w -> w.getBiomeGenForCoords(40, 40)));
        assertEquals(0, chunks.waits);
    }

    @Test
    void theGroundIsNotLoaded() throws Exception {
        assertEquals(63, seenBySearch(w -> w.getTopSolidOrLiquidBlock(40, 40)));
        assertEquals(0, chunks.waits);
    }

    @Test
    void aBlockIsAir() throws Exception {
        assertEquals(true, seenBySearch(w -> w.isAirBlock(40, 10, 40)));
        assertEquals(0, chunks.waits);
    }

    @Test
    void aTileEntityIsNotThere() throws Exception {
        assertEquals("none", seenBySearch(w -> w.getTileEntity(40, 10, 40) == null ? "none" : "one"));
        assertEquals(0, chunks.waits);
    }

    /** Without a generator to itself the same thread waits as before, and gets the real land. */
    @Test
    void outsideASearchTheChunkIsWaitedFor() throws Exception {
        chunks.work = () -> {};
        chunks.level.put(new net.minecraft.core.BlockPos(40, 99, 40), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var ground = new Object[1];
        chunks.onServerThread(() -> World.mcc$loadingReads(() -> ground[0] = world.getTopSolidOrLiquidBlock(40, 40)));
        assertEquals(100, ground[0]);
        assertEquals(1, chunks.waits);
    }
}
