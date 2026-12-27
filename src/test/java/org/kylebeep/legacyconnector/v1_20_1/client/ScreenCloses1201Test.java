package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScreenCloses1201Test {
    @Test
    void forgeUpTo118ToldOfAClosingScreen() {
        for (String version : new String[] {"1.13.2", "1.14.4", "1.16.5", "1.17.1", "1.18.2"}) assertTrue(ScreenCloses1201.told(version), version);
        for (String version : new String[] {"1.19.2", "1.20.1", "1.12.2", "", "b1.7.3"}) assertFalse(ScreenCloses1201.told(version), version);
    }
}
