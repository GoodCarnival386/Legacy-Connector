package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** An item the layer draws flat, for want of a model file, had the missing model in Forge's registry; one with a file or a blockstate had its own. */
class ItemWithoutModel1122Test {
    @Test
    void neitherFileIsTheMissingModel() {
        assertTrue(Assets1122.noModel("testmod", "wrench", Set.of()::contains));
        assertTrue(Assets1122.noModel("testmod", "wrench", Set.of("assets/testmod/models/item/other.json", "assets/other/models/item/wrench.json")::contains));
    }

    @Test
    void anItemModelFileIsAModel() {
        assertFalse(Assets1122.noModel("testmod", "wrench", Set.of("assets/testmod/models/item/wrench.json")::contains));
    }

    @Test
    void aBlockstateFileMayNameOne() {
        assertFalse(Assets1122.noModel("testmod", "wrench", Set.of("assets/testmod/blockstates/wrench.json")::contains));
    }
}
