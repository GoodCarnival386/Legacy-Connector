package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The maps of a model's quad caches, filled by many threads at once as chunk meshing does. */
class ModelCacheMapsTest {
    private static final int KEYS = 20_000, THREADS = 8;
    private static final Integer[] BOXED = new Integer[KEYS];

    static {
        for (int i = 0; i < KEYS; i++) BOXED[i] = i;
    }

    interface Fill {
        void at(int key);
    }

    private static void together(Fill fill) throws Exception {
        var pool = Executors.newFixedThreadPool(THREADS);
        try {
            CyclicBarrier start = new CyclicBarrier(THREADS);
            List<Future<Void>> all = new ArrayList<>();
            for (int t = 0; t < THREADS; t++) {
                all.add(pool.submit((Callable<Void>) () -> {
                    start.await();
                    for (int i = 0; i < KEYS; i++) fill.at(i);
                    return null;
                }));
            }
            for (Future<Void> f : all) f.get();   // throws what a thread threw
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void everyMapHoldsWhatManyThreadsPutThereAtOnce() throws Exception {
        List<Map<Integer, String>> maps = List.of(new ModelCacheMaps.Hash<>(), new ModelCacheMaps.Linked<>(), new ModelCacheMaps.Identity<>(),
                new ModelCacheMaps.Weak<>(), new ModelCacheMaps.Tree<>(), new ModelCacheMaps.Open<>(),
                new ModelCacheMaps.OpenCustom<>(new it.unimi.dsi.fastutil.Hash.Strategy<Integer>() {
                    @Override
                    public int hashCode(Integer o) {
                        return o == null ? 0 : o;
                    }

                    @Override
                    public boolean equals(Integer a, Integer b) {
                        return java.util.Objects.equals(a, b);
                    }
                }));
        for (Map<Integer, String> map : maps) {
            together(i -> {
                if (map.get(BOXED[i]) == null) map.put(BOXED[i], "v" + i);
                if (!("v" + i).equals(map.get(BOXED[i]))) throw new AssertionError(map.getClass() + " lost " + i);
            });
            assertEquals(KEYS, map.size(), map.getClass().getName());
        }
    }

    @Test
    void intMapsToo() throws Exception {
        for (Int2ObjectMap<String> map : List.<Int2ObjectMap<String>>of(new ModelCacheMaps.IntOpen<>(), new ModelCacheMaps.IntArray<>())) {
            int keys = map instanceof ModelCacheMaps.IntArray ? 500 : KEYS;   // an array map searches its whole length
            together(i -> {
                int k = i % keys;
                if (map.get(k) == null) map.put(k, "v" + k);
                if (!("v" + k).equals(map.get(k))) throw new AssertionError(map.getClass() + " lost " + k);
            });
            assertEquals(keys, map.size(), map.getClass().getName());
        }
    }

    /** A cached model made of another cached one: the value is made outside the lock, and every caller gets the one stored first. */
    @Test
    void aValueMayAskTheMapWhileItIsMade() {
        for (Map<String, Object> map : List.<Map<String, Object>>of(new ModelCacheMaps.Hash<>(), new ModelCacheMaps.Open<>())) {
            Object inner = new Object();
            Function<String, Object> make = k -> {
                assertSame(inner, map.computeIfAbsent("inner", x -> inner));
                return List.of(k);
            };
            Object made = map.computeIfAbsent("outer", make);
            assertSame(made, map.computeIfAbsent("outer", k -> new Object()));
            assertEquals(2, map.size());
            assertNull(map.get("none"));
            assertEquals("other", map.getOrDefault("none", "other"));
        }
    }
}
