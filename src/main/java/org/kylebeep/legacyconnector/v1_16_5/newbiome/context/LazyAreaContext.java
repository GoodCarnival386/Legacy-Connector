package org.kylebeep.legacyconnector.v1_16_5.newbiome.context;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.minecraft.util.LinearCongruentialGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.PixelTransformer;

/**
 * 1.16's {@code LazyAreaContext} (MCP {@code LazyAreaLayerContext}): seeds each layer from the world seed and a salt, with 1.16's linear
 * congruential mixing, and its biome noise from a java.util.Random-equivalent source (same values as 1.16).
 */
public class LazyAreaContext implements BigContext<LazyArea> {
    private final Long2IntLinkedOpenHashMap cache;
    private final int maxCache;
    private final ImprovedNoise biomeNoise;
    private final long seed;
    private long rval;

    public LazyAreaContext(int maxCache, long seed, long salt) {
        this.seed = mixSeed(seed, salt);
        this.biomeNoise = new ImprovedNoise(new LegacyRandomSource(seed));
        this.cache = new Long2IntLinkedOpenHashMap(16, 0.25F);
        this.cache.defaultReturnValue(Integer.MIN_VALUE);
        this.maxCache = maxCache;
    }

    /**
     * 1.13's {@code LazyAreaLayerContext(maxCache, index, seed, salt)}, with the same values. The game's cache there never dropped an entry when made for
     * fewer than 16 (it drops a sixteenth), so it gets the 25 that 1.14's layers use.
     */
    public LazyAreaContext(int maxCache, int index, long seed, long salt) {
        this(Math.max(maxCache, 25), seed, salt);
    }

    /** 1.13's form, as the lazy area (a mod's subclass calls it as its super method). */
    @Override
    public LazyArea func_201490_a_(AreaDimension1132 window, PixelTransformer transformer) {
        int x0 = window.func_202690_a(), z0 = window.func_202691_b();
        return createResult((x, z) -> transformer.apply(x - x0, z - z0)).moved(x0, z0);
    }

    @Override
    public LazyArea createResult(PixelTransformer transformer) {
        return new LazyArea(this.cache, this.maxCache, transformer);
    }

    @Override
    public LazyArea createResult(PixelTransformer transformer, LazyArea parent) {
        return new LazyArea(this.cache, Math.min(1024, parent.getMaxCache() * 4), transformer);
    }

    @Override
    public LazyArea createResult(PixelTransformer transformer, LazyArea first, LazyArea second) {
        return new LazyArea(this.cache, Math.min(1024, Math.max(first.getMaxCache(), second.getMaxCache()) * 4), transformer);
    }

    @Override
    public void initRandom(long x, long z) {
        long l = this.seed;
        l = LinearCongruentialGenerator.next(l, x);
        l = LinearCongruentialGenerator.next(l, z);
        l = LinearCongruentialGenerator.next(l, x);
        l = LinearCongruentialGenerator.next(l, z);
        this.rval = l;
    }

    @Override
    public int nextRandom(int bound) {
        int i = (int) Math.floorMod(this.rval >> 24, (long) bound);
        this.rval = LinearCongruentialGenerator.next(this.rval, this.seed);
        return i;
    }

    @Override
    public ImprovedNoise getBiomeNoise() {
        return this.biomeNoise;
    }

    @Override
    public long getMixedSeed() {
        return this.seed;
    }

    private static long mixSeed(long seed, long salt) {
        long l = LinearCongruentialGenerator.next(salt, salt);
        l = LinearCongruentialGenerator.next(l, salt);
        l = LinearCongruentialGenerator.next(l, salt);
        long m = LinearCongruentialGenerator.next(seed, l);
        m = LinearCongruentialGenerator.next(m, l);
        return LinearCongruentialGenerator.next(m, l);
    }
}
