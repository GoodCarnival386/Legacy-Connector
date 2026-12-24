package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Chunks the old games saved though nothing in them had changed. Entities lay in the chunk up to 1.16.5, so a chunk that had one was saved again every 600
 * ticks and when the world closed, and up to 1.12.2 a chunk was always saved when it was unloaded. Mods that keep data of their own for a chunk and write it
 * in the saving event count on that and never mark the chunk (TerraFirmaCraft counts what was panned and sluiced there). Today only a changed chunk is
 * saved, and what such a mod had counted since was gone.
 *
 * <p>Nothing here runs before an old mod listens to the saving event.
 */
public final class UnchangedChunkSaves {
    private static final int EVERY = 600;
    private static boolean entities;
    private static boolean unloaded;

    private UnchangedChunkSaves() {}

    /** A mod for 1.16.5 or older listens: chunks with an entity in them. */
    public static synchronized void withEntities() {
        if (entities) return;
        entities = true;
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.getServer().getTickCount() % EVERY == 0) mark(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> e.getServer().getAllLevels().forEach(UnchangedChunkSaves::mark));
    }

    /** A mod for 1.12.2 or older listens: those and every chunk that is unloaded. */
    public static synchronized void withEntitiesAndUnloaded() {
        withEntities();
        if (unloaded) return;
        unloaded = true;
        // posted before the chunk is saved
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel && e.getChunk() instanceof LevelChunk chunk) chunk.setUnsaved(true);
        });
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
