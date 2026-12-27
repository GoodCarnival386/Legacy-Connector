package org.kylebeep.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Density function {@code legacyconnector:climate_noise_1165}: one of the four climate noises of a 1.16 multi-noise biome source, for the climate
 * fields of the noise router. 1.16 seeded them with the source's own seed from the dimension file, plus 0 (temperature), 1 (humidity), 2 (altitude)
 * and 3 (weirdness) ({@code add}), and sampled them at quart coordinates, y 0; the biome map of a 1.16 dimension is the same in every world. A
 * source without a seed takes the world's.
 */
public final class ClimateNoise1165 implements DensityFunction.SimpleFunction {
    public static final MapCodec<ClimateNoise1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.optionalFieldOf("seed").forGetter(f -> f.seed),
            Codec.INT.optionalFieldOf("add", 0).forGetter(f -> f.add),
            NormalNoise.NoiseParameters.DIRECT_CODEC.fieldOf("noise").forGetter(f -> f.parameters)).apply(i, ClimateNoise1165::new));
    private static final KeyDispatchDataCodec<ClimateNoise1165> DATA_CODEC = KeyDispatchDataCodec.of(CODEC);

    private final Optional<Long> seed;
    private final int add;
    private final NormalNoise.NoiseParameters parameters;
    private volatile Seeded seeded;

    private record Seeded(long seed, NormalNoise noise) {}

    public ClimateNoise1165(Optional<Long> seed, int add, NormalNoise.NoiseParameters parameters) {
        this.seed = seed;
        this.add = add;
        this.parameters = parameters;
    }

    /** The value 1.16's biome source read at quart {@code x, z} (it kept it as a float). */
    float at(int quartX, int quartZ) {
        return (float) noise().getValue(quartX, 0, quartZ);
    }

    private NormalNoise noise() {
        long s = (seed.isPresent() ? seed.get() : SurfaceNoises1165.worldSeed()) + add;
        Seeded now = seeded;
        if (now == null || now.seed() != s) {
            now = new Seeded(s, Noises1165.normal(new WorldgenRandom(new LegacyRandomSource(s)), parameters.firstOctave(), parameters.amplitudes()));
            seeded = now;
        }
        return now.noise();
    }

    @Override
    public double compute(FunctionContext context) {
        return at(context.blockX() >> 2, context.blockZ() >> 2);
    }

    @Override
    public double minValue() {
        return -maxValue();
    }

    @Override
    public double maxValue() {
        return noise().maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DATA_CODEC;
    }
}
