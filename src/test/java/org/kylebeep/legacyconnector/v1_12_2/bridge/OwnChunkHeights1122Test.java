package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The height fields of a chunk a mod built from its own blocks: every read made new arrays, and what a mod wrote was lost. */
class OwnChunkHeights1122Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** One stone at 3, 60, 5 and one at 0, 30, 0. */
    private static Chunk chunk() {
        ChunkPrimer primer = new ChunkPrimer();
        primer.setBlockState(3, 60, 5, Blocks.STONE.getDefaultState());
        primer.setBlockState(0, 30, 0, Blocks.STONE.getDefaultState());
        return new Chunk(null, primer, 0, 0);
    }

    @Test
    void whatAModWritesStays() {
        Chunk chunk = chunk();
        int[] heights = Chunk.mcc$get$heightMap(chunk), rain = Chunk.mcc$get$precipitationHeightMap(chunk);
        assertEquals(0, heights[5 << 4 | 3], "as the constructor leaves it");
        assertEquals(-999, rain[5 << 4 | 3]);
        assertEquals(0, Chunk.mcc$get$heightMapMinimum(chunk));
        assertSame(heights, Chunk.mcc$get$heightMap(chunk));
        assertSame(rain, Chunk.mcc$get$precipitationHeightMap(chunk));
        Chunk.mcc$set$heightMapMinimum(chunk, Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, Chunk.mcc$get$heightMapMinimum(chunk));
        heights[5 << 4 | 3] = 42;
        rain[5 << 4 | 3] = 43;
        Chunk.mcc$set$heightMapMinimum(chunk, 42);
        assertEquals(42, chunk.getHeightValue(3, 5));
        assertEquals(42, Chunk.mcc$get$heightMapMinimum(chunk));
        assertEquals(43, Chunk.mcc$get$precipitationHeightMap(chunk)[5 << 4 | 3]);
    }

    @Test
    void generatedAndKeptWithEveryBlock() {
        Chunk chunk = chunk();
        int[] heights = Chunk.mcc$get$heightMap(chunk);
        chunk.generateSkylightMap();
        assertSame(heights, Chunk.mcc$get$heightMap(chunk), "filled, not replaced");
        assertEquals(61, chunk.getHeightValue(3, 5));
        assertEquals(31, chunk.getHeightValue(0, 0));
        assertEquals(31, Chunk.mcc$get$heightMapMinimum(chunk));
        chunk.setBlockState(new BlockPos(3, 62, 5), Blocks.STONE.getDefaultState());
        assertEquals(63, chunk.getHeightValue(3, 5));
        chunk.setBlockState(new BlockPos(3, 62, 5), Blocks.AIR.getDefaultState());
        assertEquals(61, chunk.getHeightValue(3, 5));
        chunk.setBlockState(new BlockPos(0, 30, 0), Blocks.AIR.getDefaultState());
        assertEquals(0, chunk.getHeightValue(0, 0));
        assertEquals(0, Chunk.mcc$get$heightMapMinimum(chunk));
        chunk.setBlockState(new BlockPos(9, 200, 9), Blocks.STONE.getDefaultState());
        assertEquals(201, chunk.getHeightValue(9, 9), "a section that was not there");
    }

    /** 1.12.2 looks at every layer of the highest section. */
    @Test
    void aCeilingAtTheTopOfItsSection() {
        Chunk chunk = chunk();
        chunk.setBlockState(new BlockPos(7, 126, 7), Blocks.STONE.getDefaultState());
        chunk.setBlockState(new BlockPos(7, 127, 7), Blocks.STONE.getDefaultState());
        chunk.generateHeightMap();
        assertEquals(128, chunk.getHeightValue(7, 7));
    }
}
