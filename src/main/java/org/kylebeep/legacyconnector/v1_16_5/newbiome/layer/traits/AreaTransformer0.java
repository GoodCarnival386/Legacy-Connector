package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.Context;

/** 1.16's {@code AreaTransformer0}: a layer without a parent. */
public interface AreaTransformer0 {
    default <R extends Area> AreaFactory<R> run(BigContext<R> context) {
        return () -> context.createResult((x, z) -> {
            context.initRandom(x, z);
            return this.applyPixel(context, x, z);
        });
    }

    default int applyPixel(Context context, int x, int z) {
        return func_202821_a(context, AreaDimension1132.cell(x, z), 0, 0);
    }

    /** 1.13's {@code apply(context, window, x, z)}, from the window's corner; a 1.13 layer writes this one, a later one {@link #applyPixel}. */
    default int func_202821_a(Context context, AreaDimension1132 window, int x, int z) {
        return applyPixel(context, x + window.func_202690_a(), z + window.func_202691_b());
    }
}
