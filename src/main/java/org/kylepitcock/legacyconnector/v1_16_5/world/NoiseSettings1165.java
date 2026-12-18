package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.Map;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;

/**
 * Forward stage A1: 1.16's {@code NoiseSettings} members that 1.18 dropped (the sampling scales, the top and bottom slides, the density factor and
 * offset, the surface noise kind, random density offset, island noise, amplified) and the bedrock positions of 1.16's
 * {@code NoiseGeneratorSettings}. 1.21.1's noise settings are a record of the heights and cell sizes; the 1.16 constructor makes that record and keeps
 * the rest beside it (by identity), so a 1.16 generator that reads its settings back (Twilight Forest's noise columns) gets its own values. The
 * game's settings answer 1.16 vanilla's values for the same kind of world (nether and end by their 1.21.1 sizes, else the overworld; checked
 * against the 1.16.5 game's {@code NoiseGeneratorSettings}).
 */
public final class NoiseSettings1165 {
    /** The 1.16 values of a noise settings record. */
    public record Legacy(NoiseSamplingSettings1165 sampling, NoiseSlideSettings1165 topSlide, NoiseSlideSettings1165 bottomSlide, double densityFactor,
            double densityOffset, boolean useSimplexSurfaceNoise, boolean randomDensityOffset, boolean islandNoiseOverride, boolean amplified) {
    }

    static final Legacy OVERWORLD = new Legacy(new NoiseSamplingSettings1165(0.9999999814507745D, 0.9999999814507745D, 80.0D, 160.0D),
            new NoiseSlideSettings1165(-10, 3, 0), new NoiseSlideSettings1165(-30, 0, 0), 1.0D, -0.46875D, true, true, false, false);
    static final Legacy NETHER = new Legacy(new NoiseSamplingSettings1165(1.0D, 3.0D, 80.0D, 60.0D), new NoiseSlideSettings1165(120, 3, 0),
            new NoiseSlideSettings1165(320, 4, -1), 0.0D, 0.019921875D, false, false, false, false);
    static final Legacy END = new Legacy(new NoiseSamplingSettings1165(2.0D, 1.0D, 80.0D, 160.0D), new NoiseSlideSettings1165(-3000, 64, -46),
            new NoiseSlideSettings1165(-30, 7, 1), 0.0D, 0.0D, true, false, true, false);

    private static final Map<NoiseSettings, Legacy> LEGACY = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private NoiseSettings1165() {
    }

    /** 1.16's {@code new NoiseSettings(height, sampling, topSlide, bottomSlide, sizeHorizontal, sizeVertical, densityFactor, densityOffset, ...)}. */
    public static NoiseSettings create(int height, NoiseSamplingSettings1165 sampling, NoiseSlideSettings1165 topSlide, NoiseSlideSettings1165 bottomSlide,
            int sizeHorizontal, int sizeVertical, double densityFactor, double densityOffset, boolean useSimplexSurfaceNoise, boolean randomDensityOffset,
            boolean islandNoiseOverride, boolean amplified) {
        NoiseSettings made;
        try {
            made = NoiseSettings.create(0, height, sizeHorizontal, sizeVertical);
        } catch (IllegalStateException e) {
            // a height 1.18's checks refuse (not a multiple of 16): kept as given, as 1.16 kept it
            made = new NoiseSettings(0, height, sizeHorizontal, sizeVertical);
        }
        LEGACY.put(made, new Legacy(sampling, topSlide, bottomSlide, densityFactor, densityOffset, useSimplexSurfaceNoise, randomDensityOffset,
                islandNoiseOverride, amplified));
        return made;
    }

    /** The 1.16 values a 1.16 constructor gave {@code settings}, or null for settings of the game or a data pack. */
    public static Legacy own(NoiseSettings settings) {
        return LEGACY.get(settings);
    }

    /** The 1.16 values of {@code settings}: those it was made with, else 1.16 vanilla's for its kind of world. */
    public static Legacy legacy(NoiseSettings settings) {
        Legacy own = LEGACY.get(settings);
        if (own != null) return own;
        if (settings.height() == 128 && settings.noiseSizeHorizontal() == 1 && settings.noiseSizeVertical() == 2) return NETHER;
        if (settings.height() == 128 && settings.noiseSizeHorizontal() == 2 && settings.noiseSizeVertical() == 1) return END;
        return OVERWORLD;
    }

    public static NoiseSamplingSettings1165 noiseSamplingSettings(NoiseSettings settings) {
        return legacy(settings).sampling();
    }

    public static NoiseSlideSettings1165 topSlideSettings(NoiseSettings settings) {
        return legacy(settings).topSlide();
    }

    public static NoiseSlideSettings1165 bottomSlideSettings(NoiseSettings settings) {
        return legacy(settings).bottomSlide();
    }

    public static double densityFactor(NoiseSettings settings) {
        return legacy(settings).densityFactor();
    }

    public static double densityOffset(NoiseSettings settings) {
        return legacy(settings).densityOffset();
    }

    public static boolean useSimplexSurfaceNoise(NoiseSettings settings) {
        return legacy(settings).useSimplexSurfaceNoise();
    }

    public static boolean randomDensityOffset(NoiseSettings settings) {
        return legacy(settings).randomDensityOffset();
    }

    public static boolean islandNoiseOverride(NoiseSettings settings) {
        return legacy(settings).islandNoiseOverride();
    }

    public static boolean isAmplified(NoiseSettings settings) {
        return legacy(settings).amplified();
    }

    /** 1.16's {@code getBedrockRoofPosition()}: -10 (none) for the overworld and end, 0 for the nether. */
    public static int bedrockRoofPosition(NoiseGeneratorSettings settings) {
        return legacy(settings.noiseSettings()) == NETHER ? 0 : -10;
    }

    /** 1.16's {@code getBedrockFloorPosition()}: 0, -10 (none) for the end. */
    public static int bedrockFloorPosition(NoiseGeneratorSettings settings) {
        return legacy(settings.noiseSettings()) == END ? -10 : 0;
    }

    private static volatile NoiseGeneratorSettings builtinOverworld;

    /** 1.16's {@code NoiseGeneratorSettings.BUILTIN_OVERWORLD}: the game's overworld settings. */
    public static NoiseGeneratorSettings builtinOverworld(String field) {
        NoiseGeneratorSettings s = builtinOverworld;
        if (s == null) {
            builtinOverworld = s = net.minecraft.data.registries.VanillaRegistries.createLookup()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        }
        return s;
    }
}
