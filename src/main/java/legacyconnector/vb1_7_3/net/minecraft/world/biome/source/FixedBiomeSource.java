package legacyconnector.vb1_7_3.net.minecraft.world.biome.source;

import java.util.Arrays;
import legacyconnector.vb1_7_3.net.minecraft.util.math.ChunkPos;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;

/** One biome with one climate everywhere: the source of dimensions without a biome map. It has no noise, so the base class cannot answer for it. */
public class FixedBiomeSource extends BiomeSource {
    private Biome biome;
    private double temperature;
    private double downfall;

    public FixedBiomeSource(Biome biome, double temperature, double downfall) {
        this.biome = biome;
        this.temperature = temperature;
        this.downfall = downfall;
    }

    @Override
    public Biome getBiome(ChunkPos pos) {
        return biome;
    }

    @Override
    public Biome getBiome(int x, int z) {
        return biome;
    }

    @Override
    public double getTemperature(int x, int z) {
        return temperature;
    }

    @Override
    public Biome[] getBiomesInArea(int x, int z, int width, int depth) {
        biomes = getBiomesInArea(biomes, x, z, width, depth);
        return biomes;
    }

    @Override
    public double[] create(double[] out, int x, int z, int width, int depth) {
        double[] values = room(out, width * depth);
        Arrays.fill(values, 0, width * depth, temperature);
        return values;
    }

    /** Fills the climate maps too: generators read them right after asking for the biomes. */
    @Override
    public Biome[] getBiomesInArea(Biome[] out, int x, int z, int width, int depth) {
        int size = width * depth;
        Biome[] area = out == null || out.length < size ? new Biome[size] : out;
        temperatureMap = create(temperatureMap, x, z, width, depth);
        downfallMap = room(downfallMap, size);
        Arrays.fill(downfallMap, 0, size, downfall);
        Arrays.fill(area, 0, size, biome);
        return area;
    }

    private static double[] room(double[] values, int size) {
        return values == null || values.length < size ? new double[size] : values;
    }
}
