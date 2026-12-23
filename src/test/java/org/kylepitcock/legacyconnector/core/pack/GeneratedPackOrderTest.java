package org.kylepitcock.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class GeneratedPackOrderTest {
    private static List<String> order(String... packs) {
        return GeneratedPackOrder.aboveMods(List.of(packs), Function.identity());
    }

    /** The order in the log of #158. */
    @Test
    void aPackSavedAtTheBottomGoesAboveTheMods() {
        assertEquals(List.of("legacyconnector_mod_packs", "vanilla", "mod_resources", "mod/jei", "mod/old", "legacyconnector_legacy_assets", "legacyconnector_runtime_packs_1122"),
                order("legacyconnector_mod_packs", "legacyconnector_legacy_assets", "vanilla", "mod_resources", "mod/jei", "mod/old", "legacyconnector_runtime_packs_1122"));
    }

    @Test
    void thePlayersPacksStayAboveOrBelow() {
        assertEquals(List.of("vanilla", "file/low.zip", "mod_resources", "mod/old", "legacyconnector_legacy_assets", "file/high.zip"),
                order("vanilla", "legacyconnector_legacy_assets", "file/low.zip", "mod_resources", "mod/old", "file/high.zip"));
    }

    @Test
    void aRightOrderIsLeftAlone() {
        List<String> right = List.of("vanilla", "mod_resources", "mod/old", "file/a.zip", "legacyconnector_legacy_assets", "file/b.zip");
        assertSame(right, GeneratedPackOrder.aboveMods(right, Function.identity()));
        List<String> data = List.of("legacyconnector_legacy_data", "vanilla", "mod_data");
        assertSame(data, GeneratedPackOrder.aboveMods(data, Function.identity()));
    }
}
