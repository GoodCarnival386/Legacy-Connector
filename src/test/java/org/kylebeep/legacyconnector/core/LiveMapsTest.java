package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The live map is the HashMap mods cast it to (Mekanism of 1.11.2 on each chunk load), and every way to change a HashMap reaches the store. */
class LiveMapsTest {
    private final Map<String, Integer> store = new java.util.TreeMap<>(Map.of("a", 1, "b", 2, "c", 3));
    /** Read as a chunk's tiles are: a new map per call. */
    private final Map<String, Integer> live = LiveMaps.map(() -> new HashMap<>(store), store::put, store::remove);

    @Test
    @SuppressWarnings("unchecked")
    void theCloneOfTheHashMapHoldsTheEntriesAndIsTheModsOwn() {
        HashMap<String, Integer> copy = (HashMap<String, Integer>) ((HashMap<String, Integer>) live).clone();
        assertEquals(store, copy);
        copy.remove("a");
        assertEquals(3, store.size());
        assertEquals(store, new HashMap<>(live));
        assertEquals(live, store);
        assertEquals(store.hashCode(), live.hashCode());
        assertEquals(store.toString(), new java.util.TreeMap<>(live).toString());
    }

    @Test
    void readsFollowTheStore() {
        store.put("d", 4);
        assertEquals(4, live.size());
        assertEquals(4, live.get("d"));
        assertTrue(live.containsKey("d") && live.containsValue(4) && live.keySet().contains("d") && live.values().contains(4));
        assertNull(live.get(null));
        assertEquals(9, live.getOrDefault("x", 9));
        int[] sum = {0};
        live.forEach((k, v) -> sum[0] += v);
        assertEquals(10, sum[0]);
    }

    @Test
    void writesReachTheStore() {
        assertEquals(1, live.put("a", 10));
        live.putAll(Map.of("d", 4));
        assertEquals(4, live.putIfAbsent("d", 5));
        assertEquals(6, live.computeIfAbsent("e", k -> 6));
        assertEquals(7, live.merge("e", 1, Integer::sum));
        assertNull(live.compute("d", (k, v) -> null));
        assertEquals(2, live.replace("b", 20));
        assertNull(live.replace("x", 1));
        assertEquals(Map.of("a", 10, "b", 20, "c", 3, "e", 7), store);
        live.replaceAll((k, v) -> v + 1);
        assertEquals(21, store.get("b"));
        assertEquals(4, live.remove("c"));
        assertFalse(live.remove("a", 0));
        assertEquals(Map.of("a", 11, "b", 21, "e", 8), store);
        live.clear();
        assertTrue(store.isEmpty() && live.isEmpty());
    }

    @Test
    void removalsOfItsViewsReachTheStore() {
        for (var it = live.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            if (e.getKey().equals("a")) it.remove();
            else e.setValue(e.getValue() * 2);
        }
        assertEquals(Map.of("b", 4, "c", 6), store);
        assertTrue(live.values().remove(4));
        assertTrue(live.keySet().removeAll(List.of("c", "x", "y")));
        assertTrue(store.isEmpty());
        store.putAll(Map.of("p", 1, "q", 2));
        assertTrue(live.values().removeIf(v -> v == 1));
        assertTrue(live.keySet().retainAll(List.of("none")));
        assertTrue(store.isEmpty());
        store.put("r", 1);
        for (String k : live.keySet()) live.remove(k); // the walk is over the entries of its start
        assertTrue(store.isEmpty());
    }
}
