package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.bridge.ManyKeysMap;

class ManyKeysMapTest {
    @Test
    void twoKeysMayShareOneValue() {
        BiMap<String, String> base = HashBiMap.create();
        ManyKeysMap<String, String> map = new ManyKeysMap<>(base);
        map.put("slab", "item");
        map.put("double_slab", "item");
        assertEquals("item", map.get("slab"));
        assertEquals("item", map.get("double_slab"));
        assertEquals("slab", base.inverse().get("item"));
        assertEquals(2, map.size());
        assertEquals("item", map.remove("double_slab"));
        assertNull(map.get("double_slab"));
        map.put("slab", "other");
        assertEquals("other", base.get("slab"));
    }
}
