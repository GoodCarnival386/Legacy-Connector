package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;

/** 1.16's {@code DimensionTransformer}: where a layer reads its parent. */
public interface DimensionTransformer {
    default int getParentX(int x) {
        return func_202706_a(AreaDimension1132.cell(x, 0)).func_202690_a();
    }

    default int getParentY(int z) {
        return func_202706_a(AreaDimension1132.cell(0, z)).func_202691_b();
    }

    /** 1.13's {@code apply(window)}, the window of the parent; a 1.13 layer writes this one, a later one the two above. */
    default AreaDimension1132 func_202706_a(AreaDimension1132 window) {
        int x = window.func_202690_a(), z = window.func_202691_b();
        int x1 = getParentX(x), z1 = getParentY(z);
        return new AreaDimension1132(x1, z1, getParentX(x + window.func_202688_c() - 1) - x1 + 1, getParentY(z + window.func_202689_d() - 1) - z1 + 1);
    }
}
