package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.LegacyConfig.OldBiomeGround;

class OldBiomeGroundSettingTest {
    @Test
    void trueMeansAll() {
        assertEquals(OldBiomeGround.NEW, LegacyConfig.oldBiomeGround("new"));
        assertEquals(OldBiomeGround.ALL, LegacyConfig.oldBiomeGround("all"));
        assertEquals(OldBiomeGround.ALL, LegacyConfig.oldBiomeGround("True"));
        assertEquals(OldBiomeGround.OFF, LegacyConfig.oldBiomeGround("false"));
        assertEquals(OldBiomeGround.NEW, LegacyConfig.oldBiomeGround("yes"));
    }
}
