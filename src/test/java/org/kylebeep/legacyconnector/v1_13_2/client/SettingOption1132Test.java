package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.13.2's settings by constant and its layered textures. */
class SettingOption1132Test {
    @Test
    void theConstantsAreCountedAsTheEnumDid() {
        assertEquals(0, SettingOption1132.INVERT_MOUSE.func_74381_c());
        for (SettingOption1132 option : SettingOption1132.values()) {
            assertSame(option, SettingOption1132.func_74379_a(option.ordinal()));
            assertSame(option, SettingOption1132.valueOf(option.name()));
        }
        assertNull(SettingOption1132.func_74379_a(-1));
        assertNull(SettingOption1132.func_74379_a(SettingOption1132.values().length));
    }

    @Test
    void aSliderGoesFromPlaceToValueAndBack() {
        SettingOption1132 fov = SettingOption1132.FOV;
        assertTrue(fov.func_74380_a());
        assertFalse(SettingOption1132.AUTO_JUMP.func_74380_a());
        assertEquals(70.0, fov.func_198004_b(0.5), 1e-6);
        assertEquals(0.5, fov.func_198008_a(70.0), 1e-6);
        assertEquals(110.0, fov.func_198011_c(500.0), 1e-6);
        assertEquals(120.0, SettingOption1132.FRAMERATE_LIMIT.func_198011_c(118.0), 1e-6);
    }

    @Test
    void aMaskIsDrawnInTheDyesColour() {
        assertEquals(0x0000FF, ColorMaskTexture1132.tint(0xFFFFFFFF, 0xFFFF0000), "red comes first in the image's pixels");
        assertEquals(0x800000, ColorMaskTexture1132.tint(0xFF808080, 0x0000FF));
    }
}
