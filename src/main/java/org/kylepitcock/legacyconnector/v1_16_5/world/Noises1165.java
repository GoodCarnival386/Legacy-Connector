package org.kylepitcock.legacyconnector.v1_16_5.world;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forward stage A1: 1.16's noise constructors and seeding that 1.18 changed. 1.16 built its noises from one random, octave by octave
 * ({@code new PerlinNoise(random, octaves)}); 1.18 kept that way of building them for the noises that must stay as 1.16 made them (the blended
 * terrain noise, the legacy nether biome noise), so a 1.16 mod's noise is made by those and gives the values it gave in 1.16. 1.18 dropped positive
 * octaves from that way: a mod asking for one gets 1.18's noise of the same octaves (other values, the same kind of noise).
 */
public final class Noises1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static volatile boolean warnedPositive;

    private Noises1165() {
    }

    /** 1.16's {@code new PerlinNoise(random, IntStream octaves)}. */
    public static PerlinNoise perlin(WorldgenRandom random, IntStream octaves) {
        return perlin(random, octaves.boxed().collect(Collectors.toList()));
    }

    /** 1.16's {@code new PerlinNoise(random, List<Integer> octaves)}. */
    public static PerlinNoise perlin(WorldgenRandom random, List<Integer> octaves) {
        if (octaves.isEmpty()) throw new IllegalArgumentException("Need some octaves!");
        int highest = octaves.stream().mapToInt(Integer::intValue).max().getAsInt();
        if (highest > 0) {
            if (!warnedPositive) {
                warnedPositive = true;
                LOG.warn("A 1.16 noise asks for positive octaves {}; 1.18 builds those only its own way, so its values differ from 1.16's", octaves);
            }
            return PerlinNoise.create(random, octaves);
        }
        return PerlinNoise.createLegacyForBlendedNoise(random, octaves.stream().mapToInt(Integer::intValue));
    }

    /** 1.16's {@code NormalNoise.create(random, firstOctave, amplitudes)}: two 1.16 Perlin noises of the same random. */
    public static NormalNoise normal(WorldgenRandom random, int firstOctave, DoubleList amplitudes) {
        return NormalNoise.createLegacyNetherBiome(random, new NormalNoise.NoiseParameters(firstOctave, amplitudes));
    }

    /**
     * 1.16's {@code random.setLargeFeatureWithSalt(seed, x, z, salt)}: seeds the random as 1.21.1 does and returns the seed (1.18 made it void), the
     * same {@code x * 341873128712 + z * 132897987541 + seed + salt}.
     */
    public static long setLargeFeatureWithSalt(WorldgenRandom random, long seed, int x, int z, int salt) {
        random.setLargeFeatureWithSalt(seed, x, z, salt);
        return (long) x * 341873128712L + (long) z * 132897987541L + seed + (long) salt;
    }
}
