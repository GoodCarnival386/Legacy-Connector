package org.kylebeep.legacyconnector.core.drive;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClientLooksTest {
    /** Pixels are 0xAABBGGRR. */
    @Test
    void theMissingTexturesMagentaLitOrNot() {
        assertTrue(ClientLooks.magenta(0xFFF800F8));
        assertTrue(ClientLooks.magenta(0xFF900894)); // darker, and tinted by the light
        assertFalse(ClientLooks.magenta(0xFF000000)); // its other colour says nothing by itself
        assertFalse(ClientLooks.magenta(0xFFFFFFFF));
        assertFalse(ClientLooks.magenta(0xFFB03CC8)); // purple with green in it
        assertFalse(ClientLooks.magenta(0xFFF80060)); // more blue than red
    }
}
