package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Chunks the old games saved though nothing in them had changed. Up to 1.12.2 a chunk was always saved when it was unloaded, and one with an entity in it
 * every 600 ticks and when the world closed. Up to 1.16.5 a chunk that had an entity in it when it was last saved was saved again whenever the game got to it,
 * at the unload too. Mods that keep data of their own for a chunk and write it in the saving event count on that and never mark the chunk. Today only a
 * changed chunk is saved, and what such a mod had counted since was gone.
 *
 * <p>For all these versions alike, and a little more often than some of them did: every chunk when it is unloaded, those with an entity (a player too) every
 * 600 ticks and when the server stops. Nothing here runs before a mod for one of them listens to a chunk's data.
 */
public final class UnchangedChunkSaves {
    private static final int EVERY = 600;
    private static IEventBus on;

    private UnchangedChunkSaves() {}

    public static void listen() {
        listen(NeoForge.EVENT_BUS);
    }

    static synchronized void listen(IEventBus bus) {
        if (on == bus) return;
        on = bus;
        // posted before the chunk is saved
        bus.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel && e.getChunk() instanceof LevelChunk chunk) chunk.setUnsaved(true);
        });
        bus.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.getServer().getTickCount() % EVERY == 0) mark(level);
        });
        bus.addListener((ServerStoppingEvent e) -> e.getServer().getAllLevels().forEach(UnchangedChunkSaves::mark));
    }

    static synchronized boolean listening() {
        return on != null;
    }

    static synchronized void forget() {
        on = null;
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
