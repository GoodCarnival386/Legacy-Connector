package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import org.kylebeep.legacyconnector.v1_15_2.world.LegacyOverworldGenerator1152;

/** The spawners a mod of 1.13.2 to 1.15.2 put into the overworld's generator ({@code Spawners1152Pass}): they are in a list of the level now. */
public final class Spawners1152 {
    private Spawners1152() {}

    /** Whether it was an {@code OverworldChunkGenerator}: the one of the overworld, unless that is a flat world. */
    public static boolean isOverworlds(Object generator) {
        if (generator instanceof LegacyOverworldGenerator1152) return true;
        if (!(generator instanceof ChunkGenerator g) || generator instanceof FlatLevelSource) return false;
        ServerLevel level = levelOf(g);
        return level != null && level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
    }

    public static void replace(ChunkGenerator generator, Object spawner, Class<?> kind) {
        ServerLevel level = levelOf(generator);
        if (level != null) level.customSpawners = replaced(level.customSpawners, (CustomSpawner) spawner, kind);
    }

    /** The list with {@code spawner} in the place of the one of that kind, or at the end when there is none. */
    static List<CustomSpawner> replaced(List<CustomSpawner> now, CustomSpawner spawner, Class<?> kind) {
        List<CustomSpawner> out = new ArrayList<>(now);
        int at = 0;
        while (at < out.size() && !kind.isInstance(out.get(at))) at++;
        if (at < out.size()) out.remove(at);
        if (spawner != null) out.add(at, spawner);
        return List.copyOf(out);
    }

    private static ServerLevel levelOf(ChunkGenerator generator) {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;
        for (ServerLevel level : server.getAllLevels()) if (level.getChunkSource().getGenerator() == generator) return level;
        return null;
    }
}
