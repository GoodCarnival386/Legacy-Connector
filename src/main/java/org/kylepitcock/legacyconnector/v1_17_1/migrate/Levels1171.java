package org.kylepitcock.legacyconnector.v1_17_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** Level calls of Minecraft 1.17.1 that 1.18 changed (forward stage A2, {@code forward/1.17.1/mc-calls.tsv}). */
public final class Levels1171 {
    private Levels1171() {
    }

    /** {@code level.getBiome(pos)} answered the biome; 1.18.2 answers its holder. */
    public static Biome getBiome(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).value();
    }

    /** {@code level.getNoiseBiome(x, y, z)} and a chunk's (quarter positions). */
    public static Biome getNoiseBiome(BiomeManager.NoiseBiomeSource source, int x, int y, int z) {
        return source.getNoiseBiome(x, y, z).value();
    }

    /** {@code level.getUncachedNoiseBiome(x, y, z)}: the generator's biome, not the chunk's. */
    public static Biome getUncachedNoiseBiome(LevelReader level, int x, int y, int z) {
        return level.getUncachedNoiseBiome(x, y, z).value();
    }

    /** {@code manager.getNoiseBiomeAtPosition(x, y, z)}. */
    public static Biome getNoiseBiomeAtPosition(BiomeManager manager, double x, double y, double z) {
        return manager.getNoiseBiomeAtPosition(x, y, z).value();
    }

    /** {@code manager.getNoiseBiomeAtPosition(pos)}. */
    public static Biome getNoiseBiomeAtPosition(BiomeManager manager, BlockPos pos) {
        return manager.getNoiseBiomeAtPosition(pos).value();
    }

    /** {@code manager.getNoiseBiomeAtQuart(x, y, z)}. */
    public static Biome getNoiseBiomeAtQuart(BiomeManager manager, int x, int y, int z) {
        return manager.getNoiseBiomeAtQuart(x, y, z).value();
    }
}
