package org.kylebeep.legacyconnector.v1_13_2.world;

import com.google.common.collect.MapMaker;
import java.util.concurrent.ConcurrentMap;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;

/**
 * 1.13's biome layers beside those of 1.14 and later. A 1.13 factory made the area of a window ({@link AreaDimension1132}), read from the window's corner;
 * since 1.14 it makes one area read by the cells' own coordinates. The value of a cell never hung on the window (each is seeded with its own coordinates), so
 * a 1.13 layer is asked for windows of one cell, as 1.13 asked for a single biome, and a later area is handed out moved to the window's corner.
 */
public final class Areas1132 {
    private Areas1132() {}

    /** The one area of a later factory: a mod's layer asks for its parents' windows cell by cell, and a stack must not be built again for each. */
    private static final ConcurrentMap<AreaFactory<?>, Area> WHOLE = new MapMaker().weakKeys().makeMap();

    /** {@code factory.make(window)} of a factory that makes whole areas. */
    @SuppressWarnings("unchecked")
    public static <A extends Area> A window(AreaFactory<A> factory, AreaDimension1132 window) {
        Area area = WHOLE.get(factory);
        if (area == null) {
            Area made = factory.make();
            Area was = WHOLE.putIfAbsent(factory, made);
            area = was != null ? was : made;
        }
        return (A) from(area, window);
    }

    /** {@code area} read from the window's corner. */
    public static Area from(Area area, AreaDimension1132 window) {
        return moved(area, window.func_202690_a(), window.func_202691_b());
    }

    /** An area read from the window's corner, read by the cells' own coordinates. */
    public static Area whole(Area area, AreaDimension1132 window) {
        return moved(area, -window.func_202690_a(), -window.func_202691_b());
    }

    private static Area moved(Area area, int dx, int dz) {
        if (dx == 0 && dz == 0) return area;
        return area instanceof LazyArea lazy ? lazy.moved(dx, dz) : (x, z) -> area.get(x + dx, z + dz);
    }
}
