package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The height fields of a chunk a mod built from its own blocks: every read made new arrays, and what a mod wrote was lost. */
class OwnChunkHeights1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** One stone at 3, 60, 5 and one at 0, 30, 0. */
    private static Chunk chunk() {
        Block[] blocks = new Block[65536];
        blocks[3 << 12 | 5 << 8 | 60] = Blocks.stone;
        blocks[30] = Blocks.stone;
        return new Chunk(null, blocks, 0, 0);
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
        chunk.func_150807_a(3, 62, 5, Blocks.stone, 0);
        assertEquals(63, chunk.getHeightValue(3, 5));
        chunk.func_150807_a(3, 62, 5, Blocks.air, 0);
        assertEquals(61, chunk.getHeightValue(3, 5));
        chunk.func_150807_a(0, 30, 0, Blocks.air, 0);
        assertEquals(0, chunk.getHeightValue(0, 0));
        assertEquals(0, Chunk.mcc$get$heightMapMinimum(chunk));
        chunk.func_150807_a(9, 200, 9, Blocks.stone, 0);
        assertEquals(201, chunk.getHeightValue(9, 9), "a section that was not there");
    }

    /** 1.7.10 leaves out the top layer of the highest section, as its loop starts one below. */
    @Test
    void aCeilingAtTheTopOfItsSection() {
        Chunk chunk = chunk();
        chunk.func_150807_a(7, 126, 7, Blocks.stone, 0);
        chunk.func_150807_a(7, 127, 7, Blocks.stone, 0);
        chunk.generateHeightMap();
        assertEquals(127, chunk.getHeightValue(7, 7));
    }
}
