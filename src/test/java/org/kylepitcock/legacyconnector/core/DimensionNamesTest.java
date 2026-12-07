package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class DimensionNamesTest {
    @Test
    void defaultExpandsToTheBuiltInNames() {
        List<DimensionNames.Entry> entries = DimensionNames.parse("default");
        assertEquals(DimensionNames.DEFAULTS.size(), entries.size());
        assertTrue(entries.contains(new DimensionNames.Entry("lotr", 100, "middle_earth")));
        assertTrue(entries.contains(new DimensionNames.Entry("alfheim", -105, "alfheim")));
    }

    @Test
    void laterEntryReplacesTheSameModAndId() {
        List<DimensionNames.Entry> entries = DimensionNames.parse("default, LOTR:100:Arda, mymod:-7:deep");
        assertTrue(entries.contains(new DimensionNames.Entry("lotr", 100, "arda")));
        assertFalse(entries.contains(new DimensionNames.Entry("lotr", 100, "middle_earth")));
        assertTrue(entries.contains(new DimensionNames.Entry("mymod", -7, "deep")));
        assertEquals(DimensionNames.DEFAULTS.size() + 1, entries.size());
    }

    @Test
    void noneAndBadEntries() {
        assertTrue(DimensionNames.parse("default, none").isEmpty());
        assertTrue(DimensionNames.parse("").isEmpty());
        // no id, a non-numeric id, an invalid name, the reserved dim_ prefix
        assertTrue(DimensionNames.parse("lotr:middle_earth, lotr:x:y, lotr:100:Bad Name, lotr:100:dim_100, :100:x").isEmpty());
    }

    @Test
    void everyBuiltInNameIsValidAndUnique() {
        var seen = new java.util.HashSet<String>();
        for (var e : DimensionNames.parse("default")) {
            assertTrue(net.minecraft.resources.ResourceLocation.isValidPath(e.name()), e.name());
            assertTrue(seen.add(e.mod() + ":" + e.name()), "duplicate " + e);
            assertTrue(seen.add(e.mod() + "#" + e.id()), "duplicate id " + e);
        }
    }
}
