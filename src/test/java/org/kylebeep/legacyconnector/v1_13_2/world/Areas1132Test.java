package org.kylebeep.legacyconnector.v1_13_2.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.AreaFactory;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.area.LazyArea;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.BigContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.LazyAreaContext;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.IslandLayer;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.ZoomLayer;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer2;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.DimensionOffset0Transformer;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.DimensionOffset1Transformer;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.traits.DimensionTransformer;

/** 1.13's biome layers, written as a mod did (Biomes O' Plenty), between the game's: a cell's value is the same whatever window it is read through. */
class Areas1132Test {
    private static LazyAreaContext context(long salt) {
        return new LazyAreaContext(1, 7, 1711L, salt);
    }

    /** A 1.13 layer of two parents that reads their neighbours: {@code IAreaTransformer2, IDimOffset1Transformer}. */
    static final class Neighbours implements AreaTransformer2, DimensionOffset1Transformer {
        @Override
        public int func_202709_a(Context context, AreaDimension1132 window, Area first, Area second, int x, int z) {
            return first.get(x + 1, z) * 1000 + second.get(x + 2, z + 1) * 100 + first.get(x + 1, z + 1) * 10 + context.nextRandom(10);
        }
    }

    /** A mod's own layer interface, with the bodies javac gave Biomes O' Plenty's {@code IAreaTransformer3}. */
    interface Three extends DimensionTransformer {
        int apply(Context context, AreaDimension1132 window, Area a, Area b, Area c, int x, int z);

        default <R extends Area> AreaFactory<R> apply(BigContext<R> context, AreaFactory<R> a, AreaFactory<R> b, AreaFactory<R> c) {
            AreaFactory1132<R> f = window -> {
                R x1 = a.make(func_202706_a(window)), x2 = b.make(func_202706_a(window)), x3 = c.make(func_202706_a(window));
                return context.func_201490_a_(window, (x, z) -> {
                    context.initRandom(x + window.func_202690_a(), z + window.func_202691_b());
                    return apply(context, window, x1, x2, x3, x, z);
                });
            };
            return f;
        }
    }

    static final class Mix implements Three, DimensionOffset0Transformer {
        @Override
        public int apply(Context context, AreaDimension1132 window, Area a, Area b, Area c, int x, int z) {
            return a.get(x, z) * 100 + b.get(x, z) * 10 + c.get(x, z) + 100000 * context.nextRandom(5);
        }
    }

    private static AreaFactory<LazyArea> stack() {
        AreaFactory<LazyArea> land = IslandLayer.INSTANCE.run(context(1));
        AreaFactory<LazyArea> zoomed = ZoomLayer.NORMAL.run(context(2000), land);
        AreaFactory<LazyArea> near = new Neighbours().run(context(3), zoomed, land);
        AreaFactory<LazyArea> mixed = new Mix().apply(context(4), near, zoomed, land);
        return ZoomLayer.NORMAL.run(context(2001), mixed);
    }

    @Test
    void aCellIsTheSameThroughEveryWindow() {
        Area whole = stack().make();
        AreaFactory<LazyArea> again = stack();
        Set<Integer> values = new HashSet<>();
        for (int[] corner : new int[][] {{0, 0}, {-7, 5}, {-33, -18}}) {
            Area window = again.make(new AreaDimension1132(corner[0], corner[1], 12, 12));
            for (int x = 0; x < 12; x++) {
                for (int z = 0; z < 12; z++) {
                    int value = window.get(x, z);
                    assertEquals(whole.get(corner[0] + x, corner[1] + z), value);
                    values.add(value);
                }
            }
        }
        assertTrue(values.size() > 10, "a land with many values: " + values.size());
    }

    @Test
    void aLayersNeighboursLieWhereTheyDidIn1132() {
        Area here = (x, z) -> x * 7 + z;
        AreaTransformer2 layer = new AreaTransformer2() {
            @Override
            public int func_202709_a(Context context, AreaDimension1132 window, Area first, Area second, int x, int z) {
                return first.get(x, z) * 100000 + second.get(x + 1, z + 1);
            }

            @Override
            public AreaDimension1132 func_202706_a(AreaDimension1132 window) {
                return new AreaDimension1132(window.func_202690_a() - 1, window.func_202691_b() - 1, window.func_202688_c() + 2, window.func_202689_d() + 2);
            }
        };
        assertEquals((40 - 1) * 7 + (9 - 1), layer.applyPixel(null, here, here, 40, 9) / 100000);
        assertEquals(40 * 7 + 9, layer.applyPixel(null, here, here, 40, 9) % 100000);
        assertEquals(39, layer.getParentX(40));
    }

    @Test
    void theGamesLayersTellTheirParentsWindow() {
        AreaDimension1132 near = new Neighbours().func_202706_a(new AreaDimension1132(5, -3, 16, 16));
        assertEquals("4 -4 18 18", near.func_202690_a() + " " + near.func_202691_b() + " " + near.func_202688_c() + " " + near.func_202689_d());
        assertEquals(-2, ZoomLayer.NORMAL.func_202706_a(AreaDimension1132.cell(-3, 0)).func_202690_a());
    }
}
