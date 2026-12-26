package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PassengerTicksTest {
    @Test
    void everyVersionIsAskedUntilOneCancels() {
        AtomicInteger asked = new AtomicInteger();
        assertFalse(PassengerTicks.canceled(null));
        PassengerTicks.add(e -> asked.incrementAndGet() > 1);
        PassengerTicks.add(e -> {
            asked.addAndGet(10);
            return false;
        });
        assertFalse(PassengerTicks.canceled(null));
        assertTrue(PassengerTicks.canceled(null));
        assertTrue(asked.get() == 12);
    }
}
