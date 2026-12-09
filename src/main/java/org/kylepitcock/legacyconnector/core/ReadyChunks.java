package org.kylepitcock.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The chunk of a server level that is fully loaded right now, read without waiting and from any thread. Legacy world views read blocks
 * only from such chunks (an unready chunk would make the server thread wait on generation, see the 1.7.10 {@code World.mcc$chunkReady}).
 *
 * <p>The chunk map holds the level's own chunks. Chunks a mod stores elsewhere are answered by {@code ServerChunkCache.getChunkNow}, which
 * such mods hook: Sable / Create Aeronautics keep a ship's blocks in plot chunks of their own, ~20 million blocks out, which the chunk map
 * never holds, so every legacy read on a ship answered air (RotaryCraft's placer took the clicked ship block for a replaceable one and
 * put the machine in its place). For the level's own chunks {@code getChunkNow} adds nothing: off the server thread it answers null, and
 * on it a chunk the chunk map lacks is not loaded either.
 */
public final class ReadyChunks {
    private ReadyChunks() {}

    public static LevelChunk now(ServerLevel level, int cx, int cz) {
        var holder = level.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(cx, cz));
        if (holder != null) {
            return holder.getChunkIfPresent(ChunkStatus.FULL) instanceof LevelChunk chunk ? chunk : null;
        }
        try {
            return level.getChunkSource().getChunkNow(cx, cz);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static boolean ready(ServerLevel level, int cx, int cz) {
        return now(level, cx, cz) != null;
    }
}
