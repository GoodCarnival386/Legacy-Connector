package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The optional element entries of a legacy tag that are checked against the loaded registry (and counted when absent). */
class OptionalTagEntries1201Test {
    @Test
    void onlyOptionalElementEntriesAreChecked() {
        String json = "{\"values\":[\"byg:plain\",{\"id\":\"byg:stone_arch\",\"required\":false},{\"id\":\"#byg:arches\",\"required\":false},"
                + "{\"id\":\"byg:needed\",\"required\":true},{\"id\":\"byg:red_rock_arch\",\"required\":false}]}";
        assertEquals(List.of("byg:stone_arch", "byg:red_rock_arch"), DataContainment1201.optionalElementIds(json));
        assertEquals(List.of(), DataContainment1201.optionalElementIds("{\"replace\":false}"));
    }

    /** The layer's generated data pack holds legacy content: its files referencing a left-out entry are contained like a legacy mod's. */
    @Test
    void theGeneratedDataPackIsContained() {
        org.junit.jupiter.api.Assertions.assertTrue(DataContainment1201.legacyPack("legacyconnector_legacy_data"));
        org.junit.jupiter.api.Assertions.assertFalse(DataContainment1201.legacyPack("vanilla"));
    }
    /** 1.21.1's unbound-values message lists plain ids; the older ResourceKey form is still read. */
    @Test
    void unboundIdsAreReadInBothForms() {
        assertEquals(List.of("byg:destroyed_red_rock_arch", "byg:stone_arch"), List.copyOf(DataContainment1201.unboundIds(
                "Unbound values in registry ResourceKey[minecraft:root / minecraft:worldgen/structure]: [byg:destroyed_red_rock_arch, byg:stone_arch]")));
        assertEquals(List.of("tf:tree/a"), List.copyOf(DataContainment1201.unboundIds(
                "Unbound values in registry ResourceKey[minecraft:root / minecraft:worldgen/configured_feature]: [ResourceKey[minecraft:worldgen/configured_feature / tf:tree/a]]")));
        assertEquals(List.of(), List.copyOf(DataContainment1201.unboundIds("Something else: [a:b]")));
    }
}
