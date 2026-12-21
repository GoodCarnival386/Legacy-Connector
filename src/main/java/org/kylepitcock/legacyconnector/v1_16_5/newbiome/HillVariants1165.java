package org.kylepitcock.legacyconnector.v1_16_5.newbiome;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.RegionHillsLayer;

/**
 * The hill variant 1.16 gave a biome in the overworld: its hills layer turned the inside of a biome's areas into the variant (vanilla's own pairs are
 * hard-coded; mods hook the layer, abnormals_core's {@code HillsLayerMixin} hands out what mods register through its {@code BiomeUtil.addHillBiome}).
 * The vanilla overworld runs no layer stack, so the layer is asked once per placed biome: one pixel of the layer's stand-in (with the mods' hooks)
 * inside an area of that biome alone, on noise that takes neither the mutation nor the river path. A biome that comes back changed has that variant
 * ({@code BiomePlacement} places it on the biome's hilly points). Not cached: mods register variants during setup.
 */
public final class HillVariants1165 {
    /** River noise whose {@code (n - 2) % 29} is 2: not 1 (the mutated variant) and not 0 (mutation of the hill). */
    private static final int PLAIN_NOISE = 4;

    private static final Context FIRST_DRAW = new Context() {
        @Override
        public int nextRandom(int bound) {
            return 0; // the layer's one-in-three draw for hills, and the first entry of a weighted variant list
        }

        @Override
        public ImprovedNoise getBiomeNoise() {
            return null;
        }
    };

    private HillVariants1165() {}

    /** The hill variant of {@code parent}, or null when the layer keeps the biome (or answers a biome that is not another one). */
    public static ResourceKey<Biome> of(ResourceKey<Biome> parent) {
        if (parent == null) return null;
        try {
            int id = LegacyBiomeIds1165.id(parent.location());
            int out = RegionHillsLayer.INSTANCE.applyPixel(FIRST_DRAW, (x, z) -> id, (x, z) -> PLAIN_NOISE, 0, 0);
            if (out == id) return null;
            ResourceKey<Biome> variant = LegacyBiomeIds1165.key(out);
            return variant == null || variant.equals(parent) ? null : variant;
        } catch (RuntimeException | LinkageError e) {
            return null; // a hook that fails: the biome keeps its points
        }
    }
}
