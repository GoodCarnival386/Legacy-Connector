package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A mod that cancels RenderHandEvent and draws the hands with renderItemInFirstPerson(partialTicks) gets hands: the private parts it needs exist. */
class Hands1122Test {
    @Test
    void theModernHandRendererHasWhatTheHandsNeed() {
        assertTrue(Hands1122.handsFound());
    }
}
