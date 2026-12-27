package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Data stored by a generation thread while the server thread saves the list. */
class SharedMapTest {
    @Test
    @Timeout(20)
    void anotherThreadStoresWhileTheListIsGoneThrough() {
        var map = new SharedMap<String, String>(new HashMap<>());
        map.put("a", "1");
        map.put("b", null);
        assertTrue(map.containsKey("b"));
        int[] seen = {0};
        map.forEach((k, v) -> {
            seen[0]++;
            var other = new Thread(() -> map.put("new" + k, "2"));
            other.start();
            try {
                assertTrue(other.join(java.time.Duration.ofNanos(TimeUnit.SECONDS.toNanos(5))), "the action holds the map");
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(2, seen[0]);
        assertEquals(4, map.size());
    }
}
