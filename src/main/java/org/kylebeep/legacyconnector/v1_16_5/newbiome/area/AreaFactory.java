package org.kylebeep.legacyconnector.v1_16_5.newbiome.area;

import org.kylebeep.legacyconnector.v1_13_2.world.AreaDimension1132;
import org.kylebeep.legacyconnector.v1_13_2.world.Areas1132;

/** 1.16's {@code AreaFactory}: makes the area of one layer stack. */
@FunctionalInterface
public interface AreaFactory<A extends Area> {
    A make();

    /** 1.13's {@code make(window)}, read from the window's corner. */
    default A make(AreaDimension1132 window) {
        return Areas1132.window(this, window);
    }
}
