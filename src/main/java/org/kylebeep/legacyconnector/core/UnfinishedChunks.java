package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.event.level.ChunkDataEvent;

/**
 * The game saves a chunk before all its generation steps are done. Up to 1.12.2 a chunk was in the world as soon as its land was made and was decorated when
 * its neighbours were there; both kinds were saved and read with the two data events, no matter whether they were decorated. So a chunk goes to the mods from
 * the step on that ends its land.
 *
 * <p>What went out at the save comes back at the read, and only that ({@link #told}): a save made by an earlier build, or before the mod was there, holds
 * chunks the mods never saw. Without a note of its own a mod decorates a chunk later, and the steps that follow would do it as well.
 */
public final class UnfinishedChunks {
    private static final String TOLD = "legacyconnector:unfinished_";

    private UnfinishedChunks() {}

    /** Whether the old games had this chunk already. The generator of a 1.7.10 or 1.12.2 mod makes the caves with the land, the game's in a step of their own. */
    public static boolean made(ChunkAccess chunk, boolean modsLand) {
        return chunk instanceof LevelChunk || chunk.getPersistedStatus().isOrAfter(modsLand ? ChunkStatus.NOISE : ChunkStatus.CARVERS);
    }

    /** After the mods of this version put their data into the saving event of the chunk. */
    public static void told(ChunkDataEvent.Save e, String version) {
        if (!(e.getChunk() instanceof LevelChunk)) e.getData().putBoolean(TOLD + version, true);
    }

    /** Whether the mods of this version were given the chunk when it was saved. */
    public static boolean wasTold(ChunkDataEvent.Load e, String version) {
        return e.getData().getBoolean(TOLD + version);
    }

    /**
     * The level of a chunk that was read from the disk. The event itself knows it for a finished chunk only: it asks the chunk, and an unfinished one has no level.
     * {@code ChunkSerializer.read} makes that one with the level as its measure of height.
     */
    public static Level level(ChunkDataEvent.Load e) {
        if (e.getLevel() instanceof Level level) return level;
        return e.getChunk().levelHeightAccessor instanceof ServerLevel level ? level : null;
    }
}
