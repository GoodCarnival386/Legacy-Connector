package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.ChunkDataEvent;

/** The game saves a chunk before all its generation steps are done; the old games knew no such chunk, only one that was not decorated yet. */
public final class UnfinishedChunks {
    private UnfinishedChunks() {}

    /**
     * The level of a chunk that was read from the disk. The event itself knows it for a finished chunk only: it asks the chunk, and an unfinished one has no level.
     * {@code ChunkSerializer.read} makes that one with the level as its measure of height.
     */
    public static Level level(ChunkDataEvent.Load e) {
        if (e.getLevel() instanceof Level level) return level;
        return e.getChunk().levelHeightAccessor instanceof ServerLevel level ? level : null;
    }
}
