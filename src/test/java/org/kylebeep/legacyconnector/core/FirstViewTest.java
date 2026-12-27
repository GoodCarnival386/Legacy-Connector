package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class FirstViewTest {
    private final Map<Object, Object> views = new MapMaker().weakKeys().makeMap();
    private final FirstView<Object, Object> first = new FirstView<>(views);

    /** Both threads are inside the constructor at the same time: one view counts for both, and exactly one of them made it. */
    @Test
    void twoThreadsGetOneView() throws Exception {
        for (boolean binds : new boolean[] {false, true}) {
            var pool = Executors.newFixedThreadPool(2);
            try {
                for (int round = 0; round < 200; round++) {
                    Object key = new Object();
                    var both = new CyclicBarrier(2);
                    java.util.concurrent.Callable<Object[]> ask = () -> {
                        assertTrue(first.begin(key));
                        Object made = new Object();
                        both.await(10, TimeUnit.SECONDS);
                        if (binds) first.bind(key, made);
                        return new Object[] {made, first.settle(key, made)};
                    };
                    var a = pool.submit(ask);
                    var b = pool.submit(ask);
                    Object[] x = a.get(10, TimeUnit.SECONDS), y = b.get(10, TimeUnit.SECONDS);
                    assertSame(x[1], y[1]);
                    assertSame(x[1], views.get(key));
                    assertTrue(x[0] == x[1] ^ y[0] == y[1], "one of them made it");
                }
            } finally {
                pool.shutdownNow();
            }
        }
    }

    @Test
    void aConstructorThatRecordsItsViewStillMadeIt() {
        Object key = new Object(), view = new Object();
        assertTrue(first.begin(key));
        assertTrue(first.bind(key, view));
        assertSame(view, first.settle(key, view));
    }

    /** What the constructor recorded was another object: the one it returns replaces it, as before. */
    @Test
    void theReturnedViewReplacesOneTheConstructorRecorded() {
        Object key = new Object(), inner = new Object(), view = new Object();
        first.begin(key);
        first.bind(key, inner);
        assertSame(view, first.settle(key, view));
        assertSame(view, views.get(key));
    }

    @Test
    void askedAgainWhileMakingAndRecordedLater() {
        Object key = new Object(), a = new Object(), b = new Object();
        assertTrue(first.begin(key));
        assertFalse(first.begin(key));
        first.failed(key);
        assertTrue(first.begin(key));
        first.settle(key, a);
        assertTrue(first.bind(key, b), "a host made anew takes its place");
        assertSame(b, views.get(key));
    }
}
