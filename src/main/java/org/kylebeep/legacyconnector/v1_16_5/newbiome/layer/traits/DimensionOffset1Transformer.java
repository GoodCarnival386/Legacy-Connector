package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;

/** 1.16's {@code DimensionOffset1Transformer}. */
public interface DimensionOffset1Transformer extends DimensionTransformer {
    @Override
    default int getParentX(int x) {
        return x - 1;
    }

    @Override
    default int getParentY(int z) {
        return z - 1;
    }

    /** One cell more on every side. */
    @Override
    default AreaDimension1132 func_202706_a(AreaDimension1132 window) {
        return new AreaDimension1132(window.func_202690_a() - 1, window.func_202691_b() - 1, window.func_202688_c() + 2, window.func_202689_d() + 2);
    }
}
