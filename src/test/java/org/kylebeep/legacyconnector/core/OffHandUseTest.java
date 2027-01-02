package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OffHandUseTest {
    @Test
    void theHandsChangePlacesAndBack() {
        List<String> items = new ArrayList<>(List.of("sword", "pick"));
        List<String> offhand = new ArrayList<>(List.of("torch"));
        OffHandUse.swap(items, 1, offhand);
        assertEquals(List.of("sword", "torch"), items);
        assertEquals(List.of("pick"), offhand);
        OffHandUse.swap(items, 1, offhand);
        assertEquals(List.of("sword", "pick"), items);
        assertEquals(List.of("torch"), offhand);
    }
}
