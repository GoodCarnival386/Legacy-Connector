package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;

/** A tile entity's data of a new chunk reaches the mod when the chunk is in the client's world: a gate looks at the fences beside it (#667). */
class ChunkTileData1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Holds the chunk at (-1, 2) only. */
    private static final class OneChunk extends ChunkSource {
        private final ChunkAccess chunk;

        OneChunk() throws ReflectiveOperationException {
            chunk = Allocated.of(EmptyLevelChunk.class);
        }

        @Override
        public ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean load) {
            assertFalse(load, "must not ask for the empty stand-in");
            return x == -1 && z == 2 ? chunk : null;
        }

        @Override
        public void tick(BooleanSupplier time, boolean chunks) {}

        @Override
        public String gatherStats() {
            return "";
        }

        @Override
        public int getLoadedChunksCount() {
            return 1;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return null;
        }

        @Override
        public BlockGetter getLevel() {
            return null;
        }
    }

    @Test
    void theDataWaitsForTheChunk() throws ReflectiveOperationException {
        var chunks = new OneChunk();
        BlockPos inside = new BlockPos(-3, 64, 40), outside = new BlockPos(3, 64, 40);
        assertFalse(LegacyBlockEntity.beforeItsChunk(true, false, chunks, inside));
        assertTrue(LegacyBlockEntity.beforeItsChunk(true, false, chunks, outside));
        // the server's own, and a render copy without a chunk: at once
        assertFalse(LegacyBlockEntity.beforeItsChunk(false, false, chunks, outside));
        assertFalse(LegacyBlockEntity.beforeItsChunk(true, true, chunks, outside));
    }

    /** The gate compares the metadata of the fences on its two sides, which join it from opposite directions here. */
    @Test
    void aFenceHasOneMetadataWhateverItJoins() {
        for (var fence : new net.minecraft.world.level.block.Block[] {Blocks.NETHER_BRICK_FENCE, Blocks.OAK_FENCE}) {
            var alone = fence.defaultBlockState();
            assertEquals(0, BlockBridge.legacyMeta(alone));
            assertEquals(0, BlockBridge.legacyMeta(alone.setValue(CrossCollisionBlock.EAST, true)));
            assertEquals(0, BlockBridge.legacyMeta(alone.setValue(CrossCollisionBlock.WEST, true)));
        }
    }
}
