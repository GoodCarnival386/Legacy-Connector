package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The starts of a 1.7.10 structure generator are read while others are laid out. */
class StartMapTest {
    @Test
    void startsMayBeAddedWhileOthersAreRead() {
        Map<Object, Object> starts = new StartMap();
        for (long i = 0; i < 10; i++) starts.put(i, "start " + i);
        int seen = 0;
        for (Object start : starts.values()) {
            starts.put(100L + seen, start);
            seen++;
        }
        assertEquals(10, seen);
        assertEquals(20, starts.size());
        for (Object key : starts.keySet()) starts.put(key + "b", key);
        for (Map.Entry<Object, Object> entry : starts.entrySet()) starts.put(entry.getKey() + "c", entry.getValue());
        assertEquals(80, starts.size());
    }

    @Test
    void itIsTheHashMapItWas() {
        Map<Object, Object> starts = new StartMap();
        assertInstanceOf(HashMap.class, starts);
        starts.put(1L, null);
        starts.put(2L, "b");
        assertTrue(starts.containsKey(1L));
        var values = starts.values().iterator();
        while (values.hasNext()) if ("b".equals(values.next())) values.remove();
        assertFalse(starts.containsKey(2L));
        assertEquals(1, starts.values().toArray().length);
    }
}
