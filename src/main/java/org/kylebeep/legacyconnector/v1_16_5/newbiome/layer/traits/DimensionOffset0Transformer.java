package org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;

/** 1.16's {@code DimensionOffset0Transformer}. */
public interface DimensionOffset0Transformer extends DimensionTransformer {
    @Override
    default int getParentX(int x) {
        return x;
    }

    @Override
    default int getParentY(int z) {
        return z;
    }

    @Override
    default AreaDimension1132 func_202706_a(AreaDimension1132 window) {
        return window;
    }
}
