package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

/** The same class path scan is made once; another one, or one whose result was closed, is made. */
class ClassScansTest {
    /** Settings kept as the library keeps them: in an object of its own, some in lists. */
    public static class Settings {
        private final List<String> rejected = new ArrayList<>();
        private boolean classInfo;
        private Object layer;
    }

    public static class Result {
        private final AtomicBoolean closed = new AtomicBoolean();

        public void close() {
            closed.set(true);
        }
    }

    public static class Graph {
        static int scans;
        private final Settings settings = new Settings();
        private RuntimeException failure;

        Graph(String... rejected) {
            settings.rejected.addAll(List.of(rejected));
            settings.classInfo = true;
        }

        public Result scan() {
            scans++;
            if (failure != null) throw failure;
            return new Result();
        }
    }

    @Test
    void theSameScanIsMadeOnce() {
        int before = Graph.scans;
        Result first = (Result) ClassScans.scan(new Graph("a", "b"));
        ClassScans.close(first);
        assertFalse(first.closed.get(), "kept open for the next one");
        assertSame(first, ClassScans.scan(new Graph("a", "b")));
        assertEquals(before + 1, Graph.scans);
        ClassScans.release(0);
        assertFalse(first.closed.get(), "in use");
        ClassScans.close(first);
        ClassScans.release(0);
        assertTrue(first.closed.get());
        assertNotSame(first, ClassScans.scan(new Graph("a", "b")));
    }

    @Test
    void anotherScanIsMade() {
        Object first = ClassScans.scan(new Graph("c"));
        assertNotSame(first, ClassScans.scan(new Graph("d")));
        Graph layered = new Graph("c");
        layered.settings.layer = new Object();
        assertNotSame(first, ClassScans.scan(layered));
        Graph other = new Graph("c");
        other.settings.layer = new Object();
        assertNotSame(ClassScans.scan(layered), ClassScans.scan(other), "another module layer");
    }

    @Test
    void aResultClosedPastTheHelperIsNotHandedOut() {
        Result first = (Result) ClassScans.scan(new Graph("e"));
        first.close();
        assertNotSame(first, ClassScans.scan(new Graph("e")));
    }

    @Test
    void aResultInUseIsNotSharedWithAnother() {
        Object first = ClassScans.scan(new Graph("g"));
        assertNotSame(first, ClassScans.scan(new Graph("g")));
    }

    @Test
    void aResultThatIsNeverClosedGoesWithItsUser() throws InterruptedException {
        var ref = new java.lang.ref.WeakReference<>(ClassScans.scan(new Graph("h")));
        for (int i = 0; i < 50 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(20);
        }
        assertEquals(null, ref.get());
    }

    @Test
    void aResultClosedPastTheHelperIsForgotten() {
        Result result = (Result) ClassScans.scan(new Graph("i"));
        int before = ClassScans.known();
        result.close();
        assertEquals(before - 1, ClassScans.known());
    }

    public static class OtherVersion {
        public static class Result {
            boolean ended;

            public void close() {
                ended = true;
            }
        }

        public Result scan() {
            return new Result();
        }
    }

    @Test
    void aResultThatDoesNotSayWhetherItIsClosedIsClosedAtOnce() {
        var result = (OtherVersion.Result) ClassScans.scan(new OtherVersion());
        ClassScans.close(result);
        assertTrue(result.ended);
    }

    @Test
    void aFailureReachesTheMod() {
        Graph graph = new Graph("f");
        graph.failure = new IllegalArgumentException("x");
        assertSame(graph.failure, assertThrows(IllegalArgumentException.class, () -> ClassScans.scan(graph)));
    }
}
