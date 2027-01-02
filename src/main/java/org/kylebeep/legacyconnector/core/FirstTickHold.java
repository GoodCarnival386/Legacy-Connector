package org.kylebeep.legacyconnector.core;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Whether an old mod's tile entity in new land waits with its first tick. One that world generation placed may reach far in that tick or soon after
 * (a village's wall is built by a tile entity, chunks away from it), and what it reaches into is read and written at once, as 1.7.10 did, whose chunks
 * cost a fraction of today's: beside land still being generated the server stood seconds waiting. While chunks around it are on their way the tile
 * entity does not tick; the worker threads finish them meanwhile. Land a player has stayed at is not new, and no tile entity waits longer than
 * {@value #MAX_TICKS} ticks.
 */
public final class FirstTickHold {
    private FirstTickHold() {}

    static final int RADIUS = 6, MAX_TICKS = 200, NEW_LAND = 600;
    /** What {@link #next} answers once the tile entity ticks. */
    public static final int STARTED = -1;

    /** The new count of ticks waited, or {@link #STARTED}. {@code inhabited}: how long players have been near its chunk. */
    public static int next(int waited, long inhabited, BooleanSupplier onTheWay) {
        return waited != STARTED && waited < MAX_TICKS && inhabited < NEW_LAND && onTheWay.getAsBoolean() ? waited + 1 : STARTED;
    }

    // one answer a chunk and tick: new land has many tile entities in one chunk
    private static ServerLevel cachedLevel;
    private static long cachedTick;
    private static final Long2BooleanOpenHashMap CACHE = new Long2BooleanOpenHashMap();

    /** Whether a chunk within {@value #RADIUS} of this one is asked for and not finished. On the server thread. */
    public static boolean onTheWay(ServerLevel level, ChunkPos at) {
        if (level != cachedLevel || level.getGameTime() != cachedTick) {
            CACHE.clear();
            cachedLevel = level;
            cachedTick = level.getGameTime();
        }
        long key = at.toLong();
        if (CACHE.containsKey(key)) return CACHE.get(key);
        boolean pending = false;
        for (int x = at.x - RADIUS; !pending && x <= at.x + RADIUS; x++) {
            for (int z = at.z - RADIUS; !pending && z <= at.z + RADIUS; z++) pending = level.getChunkSource().hasChunk(x, z) && !ReadyChunks.ready(level, x, z);
        }
        CACHE.put(key, pending);
        return pending;
    }

    /** At a server's stop: no level is kept. */
    public static void drop() {
        CACHE.clear();
        cachedLevel = null;
    }
}
