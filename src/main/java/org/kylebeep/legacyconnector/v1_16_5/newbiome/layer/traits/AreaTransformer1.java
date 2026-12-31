package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_13_2.world.Areas1132;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;

/** 1.16's {@code AreaTransformer1}: a layer with one parent. */
public interface AreaTransformer1 extends DimensionTransformer {
    default <R extends Area> AreaFactory<R> run(BigContext<R> context, AreaFactory<R> parent) {
        return () -> {
            R area = parent.make();
            return context.createResult((x, z) -> {
                context.initRandom(x, z);
                return this.applyPixel(context, area, x, z);
            }, area);
        };
    }

    default int applyPixel(BigContext<?> context, Area area, int x, int z) {
        AreaDimension1132 window = AreaDimension1132.cell(x, z);
        return func_202712_a(context, window, Areas1132.from(area, func_202706_a(window)), 0, 0);
    }

    /** 1.13's {@code apply(context, window, parent, x, z)}: the parent is read from the corner of its own window ({@link #func_202706_a}). */
    default int func_202712_a(BigContext<?> context, AreaDimension1132 window, Area area, int x, int z) {
        return applyPixel(context, Areas1132.whole(area, func_202706_a(window)), x + window.func_202690_a(), z + window.func_202691_b());
    }
}
