package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.DeferredGenWrites;

/** A chunk's population that runs in the step of the chunk beside it. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class LateRegionTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        // the state ids are filled when the registries are baked, which a unit test never does
        var state = Blocks.BRICKS.defaultBlockState();
        if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) Block.BLOCK_STATE_REGISTRY.add(state);
    }

    /** What a modern feature sets in a chunk beside the populated one that the running step does not hold is not lost. */
    @Test
    void aBlockForAChunkTheStepDoesNotHoldWaits() throws Exception {
        var held = GenRegionForTests.empty(); // the step of chunk 0, 0
        var region = Allocated.of(LateRegion.class);
        Allocated.set(region, LateRegion.class, "held", held);
        Allocated.set(region, WorldGenRegion.class, "center", held.getChunk(-1, 0));
        Allocated.set(region, WorldGenRegion.class, "level", held.getLevel());
        assertTrue(region.holds(-1, 0));
        assertFalse(region.holds(-2, 0));
        BlockPos beyond = new BlockPos(-20, 70, 5);
        assertFalse(region.ensureCanWrite(beyond), "nothing may write into the chunk itself");
        DeferredGenWrites.dropped(() -> {
            assertTrue(region.setBlock(beyond, Blocks.BRICKS.defaultBlockState(), 2));
            assertSame(Blocks.BRICKS, DeferredGenWrites.pendingState(held.getLevel(), beyond).getBlock());
        });
        assertNull(DeferredGenWrites.pendingState(held.getLevel(), beyond));
    }
}
