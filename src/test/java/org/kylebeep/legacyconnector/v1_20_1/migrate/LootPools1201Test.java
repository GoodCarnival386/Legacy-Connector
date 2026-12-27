package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

class LootPools1201Test {
    @Test
    void forgesFirstPoolOfAGameTableIsNeoForgesPool0() {
        Map<String, Integer> several = Map.of("pool0", 0, "pool1", 1);
        assertEquals(0, LootPools1201.forge("main", several::get));
        assertEquals(1, LootPools1201.forge("pool1", several::get));
        assertNull(LootPools1201.forge("other", several::get));
        assertEquals(2, LootPools1201.forge("main", Map.of("main", 2, "pool0", 3)::get));
        assertNull(LootPools1201.forge("main", Map.of("own", 4)::get));
    }
}
