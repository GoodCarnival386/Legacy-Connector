package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class ChunkBlocksTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static LevelChunkSection section(PalettedContainer<BlockState> states) {
        return new LevelChunkSection(states, null);
    }

    private static PalettedContainer<BlockState> air() {
        return new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.AIR.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES);
    }

    @Test
    void theBlockAtItsPlaceInTheSection() {
        var states = air();
        states.set(3, 5, 14, Blocks.STONE.defaultBlockState());
        states.set(14, 5, 3, Blocks.CAVE_AIR.defaultBlockState());
        var section = section(states);
        // world coordinates on both sides of zero
        assertSame(Blocks.STONE.defaultBlockState(), ChunkBlocks.in(section, 3, 5, 14));
        assertSame(Blocks.STONE.defaultBlockState(), ChunkBlocks.in(section, -13, -59, -2));
        assertSame(Blocks.CAVE_AIR.defaultBlockState(), ChunkBlocks.in(section, 14, 69, 3));
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) assertSame(section.getBlockState(x, y, z), ChunkBlocks.in(section, x + 32, y + 48, z - 16));
            }
        }
    }

    /** As the game's own chunk answers for a section that holds nothing but air of any kind. */
    @Test
    void aSectionOfAirIsPlainAir() {
        var states = air();
        states.set(1, 1, 1, Blocks.CAVE_AIR.defaultBlockState());
        assertSame(Blocks.AIR.defaultBlockState(), ChunkBlocks.in(section(states), 1, 1, 1));
    }
}
