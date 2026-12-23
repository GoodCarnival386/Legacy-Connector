package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A library the loader bridged for one version family counts as loaded for the mods of that family only. */
class BridgedIdsTest {
    private static final String PROPERTY = "legacyconnector.bridgedMods";
    private String before;

    @BeforeEach
    void set() {
        before = System.getProperty(PROPERTY);
        System.setProperty(PROPERTY, "Baubles,1.7.10:Forestry,1.12.2:jei");
    }

    @AfterEach
    void restore() {
        if (before == null) System.clearProperty(PROPERTY);
        else System.setProperty(PROPERTY, before);
    }

    @Test
    void anIdCountsForItsFamily() {
        assertEquals(List.of("Baubles", "Forestry"), LegacyMods.bridgedIds("1.7.10"));
        assertEquals(List.of("Baubles", "Forestry"), LegacyMods.bridgedIds("1.4.7"));
        assertEquals(List.of("Baubles", "jei"), LegacyMods.bridgedIds("1.12.2"));
        assertEquals(List.of("Baubles", "jei"), LegacyMods.bridgedIds("1.10.2"));
    }

    @Test
    void nothingBridged() {
        System.setProperty(PROPERTY, "");
        assertEquals(List.of(), LegacyMods.bridgedIds("1.7.10"));
    }
}
