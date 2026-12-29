package org.kylebeep.legacyconnector.v1_13_2.world;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;

/** A 1.13 mod's own {@code IAreaFactory} (a lambda of its layer interfaces, forward/1.13.2/lib-lambdas.tsv): it makes the area of a window. */
@FunctionalInterface
public interface AreaFactory1132<A extends Area> extends AreaFactory<A> {
    @Override
    A make(AreaDimension1132 window);

    /** The whole area the game's layers and {@code Layer} read; the biome layers know one kind of area, the lazy one. */
    @Override
    @SuppressWarnings("unchecked")
    default A make() {
        Long2IntLinkedOpenHashMap cache = new Long2IntLinkedOpenHashMap(16, 0.25F);
        cache.defaultReturnValue(Integer.MIN_VALUE);
        return (A) new LazyArea(cache, 1024, (x, z) -> make(AreaDimension1132.cell(x, z)).get(0, 0));
    }
}
