package org.kylebeep.legacyconnector.core.entity;

import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * One pass of natural spawning over the chunks near players, asked for by a mod on top of the one the game makes every tick (a blood moon
 * calls the old spawner a few more times). The game's own rules and caps decide, as in ServerChunkCache.tickChunks.
 */
public final class NaturalSpawnPass {
    private NaturalSpawnPass() {}

    /** Returns how many mobs came. {@code persistent}: also the kinds that stay, which the game tries every 400th tick. */
    public static int run(ServerLevel level, boolean hostile, boolean peaceful, boolean persistent) {
        if (level == null || !hostile && !peaceful || level.isDebug() || !level.getServer().isSameThread()) return 0;
        var source = level.getChunkSource();
        var last = source.getLastSpawnState();
        if (last == null) return 0;
        var state = NaturalSpawner.createState(last.getSpawnableChunkCount(), level.getAllEntities(), (pos, use) -> {
            var chunk = chunk(source, pos);
            if (chunk != null) use.accept(chunk);
        }, new LocalMobCapCalculator(source.chunkMap));
        int before = count(state);
        var chunks = new java.util.ArrayList<LevelChunk>();
        for (var holder : source.chunkMap.getChunks()) {
            var chunk = holder.getTickingChunk();
            if (chunk != null) chunks.add(chunk);
        }
        net.minecraft.Util.shuffle(chunks, level.random);
        for (var chunk : chunks) {
            var pos = chunk.getPos();
            if (level.isNaturalSpawningAllowed(pos) && source.chunkMap.anyPlayerCloseEnoughForSpawning(pos) && level.getWorldBorder().isWithinBounds(pos)) {
                NaturalSpawner.spawnForChunk(level, chunk, state, peaceful, hostile, persistent);
            }
        }
        return count(state) - before;
    }

    private static LevelChunk chunk(ServerChunkCache source, long pos) {
        var holder = source.getVisibleChunkIfPresent(pos);
        return holder == null ? null : holder.getFullChunkFuture().getNow(net.minecraft.server.level.ChunkHolder.UNLOADED_LEVEL_CHUNK).orElse(null);
    }

    private static int count(NaturalSpawner.SpawnState state) {
        int sum = 0;
        for (int n : state.getMobCategoryCounts().values()) sum += n;
        return sum;
    }
}
