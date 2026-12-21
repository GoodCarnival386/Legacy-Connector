package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A 1.16 mod's direct {@code IChunk.setBlockState} during world generation. A world generation region hands out every chunk in its cache, and since
 * 1.18 the outer ones may still be filling their terrain on a background thread ({@code wgen_fill_noise}); 1.16 had no threading check, so a
 * structure processor that wrote one block into such a neighbour (Repurposed Structures' CloseOffAirSourcesProcessor seals fluids at the template's
 * edges, in whichever chunk the block falls) raced the fill unnoticed, where 1.21.1's PalettedContainer check stops the server. A write into a chunk
 * whose terrain is not filled yet is left out, as vanilla's own region refuses writes outside its write radius ({@code WorldGenRegion.ensureCanWrite}).
 */
public final class ChunkWrites1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ChunkWrites1165");
    private static final AtomicInteger REPORTED = new AtomicInteger();

    private ChunkWrites1165() {}

    /** {@code chunk.setBlockState(pos, state, moved)}; null (no previous state) when the chunk's terrain is not generated yet. */
    public static BlockState setBlockState(ChunkAccess chunk, BlockPos pos, BlockState state, boolean moved) {
        if (!writable(chunk)) {
            if (REPORTED.getAndIncrement() < 20) {
                LOG.warn("A legacy 1.16 mod wrote {} at {} into chunk {} before its terrain was generated (status {}); the write is left out, as vanilla "
                        + "world generation does outside its write radius", state, pos, chunk.getPos(), chunk.getPersistedStatus());
            }
            return null;
        }
        return chunk.setBlockState(pos, state, moved);
    }

    /** A level chunk, or a proto chunk whose noise step has finished. */
    static boolean writable(ChunkAccess chunk) {
        return !(chunk instanceof ProtoChunk) || chunk.getPersistedStatus().isOrAfter(ChunkStatus.NOISE);
    }
}
