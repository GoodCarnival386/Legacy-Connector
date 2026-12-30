package org.kylebeep.legacyconnector.v1_16_5.newbiome.context;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_13_2.world.Areas1132;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.PixelTransformer;

/** 1.16's {@code BigContext} (MCP {@code IExtendedNoiseRandom}): a context that makes areas and seeds itself per pixel. */
public interface BigContext<R extends Area> extends Context {
    void initRandom(long x, long z);

    R createResult(PixelTransformer transformer);

    default R createResult(PixelTransformer transformer, R parent) {
        return createResult(transformer);
    }

    default R createResult(PixelTransformer transformer, R first, R second) {
        return createResult(transformer);
    }

    default int random(int a, int b) {
        return nextRandom(2) == 0 ? a : b;
    }

    default int random(int a, int b, int c, int d) {
        int i = nextRandom(4);
        if (i == 0) return a;
        if (i == 1) return b;
        return i == 2 ? c : d;
    }

    long getMixedSeed();

    // ------------------------------------------------------------------ 1.13.2: areas of a window, under their 1.13 ids

    /** 1.13's {@code makeArea(window, transformer)}: both are read from the window's corner. */
    @SuppressWarnings("unchecked")
    default R func_201490_a_(AreaDimension1132 window, PixelTransformer transformer) {
        int x0 = window.func_202690_a(), z0 = window.func_202691_b();
        return (R) Areas1132.from(createResult((x, z) -> transformer.apply(x - x0, z - z0)), window);
    }

    /** 1.13's {@code makeArea(window, transformer, parent)}. */
    default R func_201489_a_(AreaDimension1132 window, PixelTransformer transformer, R parent) {
        return func_201490_a_(window, transformer);
    }

    /** 1.13's {@code makeArea(window, transformer, first, second)}. */
    default R func_201488_a_(AreaDimension1132 window, PixelTransformer transformer, R first, R second) {
        return func_201490_a_(window, transformer);
    }

    /** 1.13's {@code selectRandomly(choices)}. */
    default int func_202697_a(int... choices) {
        return choices[nextRandom(choices.length)];
    }
}
