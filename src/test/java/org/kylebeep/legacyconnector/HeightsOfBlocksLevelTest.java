package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The pretend level of the tests answers a height for the place that was asked. */
class HeightsOfBlocksLevelTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void everyChunkHasItsOwnHeights() throws Exception {
        var stone = Blocks.STONE.defaultBlockState();
        var level = BlocksLevel.of(Map.of(new BlockPos(5, 70, 6), stone, new BlockPos(16 + 5, 80, 6), stone, new BlockPos(-32 + 5, 90, -16 + 6), stone)).withServer();
        assertEquals(71, level.getHeight(Heightmap.Types.WORLD_SURFACE, 5, 6));
        assertEquals(81, level.getHeight(Heightmap.Types.WORLD_SURFACE, 16 + 5, 6));
        assertEquals(91, level.getHeight(Heightmap.Types.WORLD_SURFACE, -32 + 5, -16 + 6));
        assertEquals(level.getMinBuildHeight(), level.getHeight(Heightmap.Types.WORLD_SURFACE, 32 + 5, 6), "nothing there");
        assertSame(level.getChunk(1, 0), level.getChunk(1, 0));
    }
}
