package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Chunks the old games saved though nothing in them had changed. Up to 1.12.2 a chunk was always saved when it was unloaded, and one with an entity in it
 * every 600 ticks and when the world closed. Up to 1.16.5 a chunk that had an entity in it when it was last saved was saved again whenever the game got to it,
 * at the unload too. Mods that keep data of their own for a chunk and write it in the saving event count on that and never mark the chunk. Today only a
 * changed chunk is saved, and what such a mod had counted since was gone.
 *
 * <p>For all these versions alike, and a little more often than some of them did: every chunk when it is unloaded, and those with an entity (a player too)
 * every 600 ticks. When the world closes every chunk is unloaded. Nothing here runs before a mod for one of them listens to a chunk's data.
 */
public final class UnchangedChunkSaves {
    private static final int EVERY = 600;
    private static volatile boolean listening;
    private static boolean ticking;

    private UnchangedChunkSaves() {}

    public static synchronized void listen() {
        listening = true;
        if (ticking) return;
        ticking = true;
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.getServer().getTickCount() % EVERY == 0) mark(level);
        });
    }

    /**
     * From {@code LevelChunk.setLoaded(false)}, the first step of an unload. The unload event is too late: the game posts it before it saves the chunk, but
     * C2ME after that.
     */
    public static void unloading(LevelChunk chunk) {
        if (!listening || !(chunk.getLevel() instanceof ServerLevel)) return;
        chunk.setUnsaved(true);
    }

    /**
     * Hands the saving event to mods for 1.12.2 and older. Their game took a chunk for unchanged once the event was over, today's does so before it: a chunk
     * its mod marks in there was saved a second time right after its unload, when the mod had already dropped what it knew of it.
     */
    public static void saving(ChunkAccess chunk, Runnable event) {
        boolean unsaved = chunk.isUnsaved();
        try {
            event.run();
        } finally {
            if (!unsaved) chunk.setUnsaved(false);
        }
    }

    static boolean listening() {
        return listening;
    }

    static void forget() {
        listening = false;
    }

    private static void mark(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity == null) continue;
            var at = entity.chunkPosition();
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk != null) chunk.setUnsaved(true);
        }
    }
}
