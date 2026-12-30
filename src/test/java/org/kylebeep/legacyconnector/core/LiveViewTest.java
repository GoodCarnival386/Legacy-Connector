package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Each way a mod takes something out of a collection it was handed is told once; reading tells nothing. */
class LiveViewTest {
    private final List<String> told = new ArrayList<>();

    private LiveView.Mapped<Integer, String> map() {
        told.clear();
        var map = new LiveView.Mapped<Integer, String>(v -> told.add("+" + v), v -> told.add("-" + v));
        map.hold(1, "a");
        map.hold(2, "b");
        map.hold(3, "c");
        assertTrue(told.isEmpty(), "filling it tells nothing");
        return map;
    }

    @Test
    void aCollection() {
        var values = LiveView.of(new ArrayList<>(List.of("a", "b", "c")), v -> told.add("-" + v));
        assertEquals(List.of("a", "b", "c"), new ArrayList<>(values));
        assertTrue(told.isEmpty());
        values.removeIf("b"::equals);
        assertTrue(values.remove("c"));
        assertFalse(values.remove("c"));
        values.clear();
        assertEquals(List.of("-b", "-c", "-a"), told);
        assertTrue(values.isEmpty());
    }

    @Test
    void theMapItself() {
        var map = map();
        assertEquals("a", map.remove(1));
        assertNull(map.remove(1));
        assertFalse(map.remove(2, "x"));
        assertTrue(map.remove(2, "b"));
        map.put(4, "d");
        map.putAll(Map.of(5, "e"));
        assertEquals("d", map.putIfAbsent(4, "x"));
        map.clear();
        assertEquals(List.of("-a", "-b", "+d", "+e", "-c", "-d", "-e"), told);
    }

    @Test
    void itsKeysValuesAndEntries() {
        var map = map();
        assertTrue(map.keySet().remove(1));
        assertTrue(map.values().remove("b"));
        assertTrue(map.entrySet().removeIf(e -> e.getKey() == 3));
        assertEquals(List.of("-a", "-b", "-c"), told);
        assertTrue(map.isEmpty());

        map = map();
        for (var each = map.keySet().iterator(); each.hasNext();) if (each.next() != 2) each.remove();
        assertEquals(List.of("-a", "-c"), told);
        assertEquals(Map.of(2, "b"), map);
    }

    @Test
    void aCopyIsTheModsOwn() {
        var map = map();
        ((HashMap<?, ?>) map.clone()).clear();
        new HashMap<>(map).clear();
        assertTrue(told.isEmpty());
        assertEquals(3, map.size());
    }
}
