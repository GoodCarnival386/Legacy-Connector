package org.kylepitcock.legacyconnector.v1_16_5.world;

import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.Mth;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.16's {@code new WorldGenRegion(level, chunks)} (also a subclass's super call; 1.17 to 1.20.1 kept a chunk list): a square of chunks, row by row,
 * its centre the middle one. 1.21.1's region reads its chunks from a cache of generation holders around the centre and takes the generation step it
 * runs for; these give it the same chunks ({@code =args} row, 1.16.5 mc-calls). The step is the one that brings the centre to the status it has, as
 * 1.16's region served the status the centre was being generated to (the full chunk's step for a chunk past features).
 */
public final class Regions1165 {
    private Regions1165() {
    }

    /** The chunks of the list by position, in a cache around the list's centre; a cell the list leaves out holds no chunk. */
    public static StaticCache2D<GenerationChunkHolder> cache(List<?> chunks) {
        ChunkAccess center = center(chunks);
        Map<ChunkPos, ChunkAccess> byPos = new HashMap<>();
        for (Object o : chunks) if (o instanceof ChunkAccess c) byPos.put(c.getPos(), c);
        int size = Mth.floor(Math.sqrt(chunks.size()));
        return StaticCache2D.create(center.getPos().x, center.getPos().z, Math.max(0, size / 2), (x, z) -> holder(new ChunkPos(x, z), byPos.get(new ChunkPos(x, z))));
    }

    /** The middle chunk of the list (1.16: {@code list.get(list.size() / 2)}). */
    public static ChunkAccess center(List<?> chunks) {
        if (chunks.isEmpty()) throw new IllegalArgumentException("WorldGenRegion with no chunks");
        return (ChunkAccess) chunks.get(chunks.size() / 2);
    }

    /** The generation step to the status the centre chunk has. */
    public static ChunkStep step(List<?> chunks) {
        ChunkStatus status = center(chunks).getPersistedStatus();
        if (status == null || status == ChunkStatus.EMPTY) status = ChunkStatus.STRUCTURE_STARTS;
        return ChunkPyramid.GENERATION_PYRAMID.getStepTo(status);
    }

    private static GenerationChunkHolder holder(ChunkPos pos, ChunkAccess chunk) {
        return new GenerationChunkHolder(pos) {
            @Override
            public int getTicketLevel() {
                return 33;
            }

            @Override
            public int getQueueLevel() {
                return 33;
            }

            @Override
            public ChunkAccess getChunkIfPresentUnchecked(ChunkStatus status) {
                return chunk;
            }
        };
    }
}
