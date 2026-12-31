package org.kylebeep.legacyconnector.core.host;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TrackingRangeTest {
    @Test
    void aShortRangeStaysShort() {
        assertEquals(1, TrackingRange.chunks(10));
        assertEquals(1, TrackingRange.chunks(16));
        assertEquals(2, TrackingRange.chunks(17));
        assertEquals(3, TrackingRange.chunks(48));
        assertEquals(4, TrackingRange.chunks(64));
        assertEquals(16, TrackingRange.chunks(256));
        assertEquals(4, TrackingRange.chunks(0), "none given");
        assertEquals(134217728, TrackingRange.chunks(Integer.MAX_VALUE));
    }
}
