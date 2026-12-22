package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Which sheets of an old item model become the blended one (the sheets themselves need a client). */
class ItemBlend1122Test {
    @Test void cutoutSheetsBecomeOneBlendedSheet() {
        assertEquals(List.of("blend"), ItemBlend1122.swap(List.of("cutout", "cutout_mipped"), s -> s.startsWith("cutout"), "blend"));
        assertEquals(List.of("solid", "blend"), ItemBlend1122.swap(List.of("solid", "cutout", "blend"), s -> s.startsWith("cutout"), "blend"));
    }

    @Test void otherSheetsStay() {
        List<String> chosen = List.of("translucent");
        assertSame(chosen, ItemBlend1122.swap(chosen, s -> s.startsWith("cutout"), "blend"));
    }
}
