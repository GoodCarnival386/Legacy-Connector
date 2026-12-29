package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_13_2.world.Areas1132;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.Context;

/** 1.16's {@code AreaTransformer2}: a layer that merges two parents. */
public interface AreaTransformer2 extends DimensionTransformer {
    default <R extends Area> AreaFactory<R> run(BigContext<R> context, AreaFactory<R> first, AreaFactory<R> second) {
        return () -> {
            R a = first.make();
            R b = second.make();
            return context.createResult((x, z) -> {
                context.initRandom(x, z);
                return this.applyPixel(context, a, b, x, z);
            }, a, b);
        };
    }

    default int applyPixel(Context context, Area first, Area second, int x, int z) {
        AreaDimension1132 window = AreaDimension1132.cell(x, z), parents = func_202706_a(window);
        return func_202709_a(context, window, Areas1132.from(first, parents), Areas1132.from(second, parents), 0, 0);
    }

    /** 1.13's {@code apply(context, window, first, second, x, z)}: the parents are read from the corner of their own window ({@link #func_202706_a}). */
    default int func_202709_a(Context context, AreaDimension1132 window, Area first, Area second, int x, int z) {
        AreaDimension1132 parents = func_202706_a(window);
        return applyPixel(context, Areas1132.whole(first, parents), Areas1132.whole(second, parents), x + window.func_202690_a(), z + window.func_202691_b());
    }
}
