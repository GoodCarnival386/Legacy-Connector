package legacyconnector.v1_12_2.net.minecraft.world.biome;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;

/** The shattered savanna: bare stone and coarse dirt where the surface noise is high. */
public class BiomeSavannaMutated extends BiomeSavanna {
    public BiomeSavannaMutated(BiomeProperties properties) {
        super(properties);
        decorator.treesPerChunk = 2;
        decorator.flowersPerChunk = 2;
        decorator.grassPerChunk = 5;
    }

    @Override
    public void genTerrainBlocks(World worldIn, Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal) {
        if (noiseVal > 1.75D) mcc$ground("stone", 0, "stone", 0);
        else if (noiseVal > -0.5D) mcc$ground("dirt", 1, "dirt", 0);
        else mcc$ground("grass", 0, "dirt", 0);
        generateBiomeTerrain(worldIn, rand, chunkPrimerIn, x, z, noiseVal);
    }
}
