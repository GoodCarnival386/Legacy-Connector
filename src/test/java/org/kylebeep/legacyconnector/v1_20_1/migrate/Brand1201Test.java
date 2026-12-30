package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Forge's BrandingControl answered "forge"; a mod that knows only the loaders of its time stops at "neoforge". */
class Brand1201Test {
    @Test
    void aForgeModReadsForge() {
        assertEquals("forge", Brand1201.client());
        assertEquals("forge", Brand1201.forge("neoforge"));
    }

    @Test
    void aNameAnotherModGaveTheGameStays() {
        assertEquals("mypack", Brand1201.forge("mypack"));
    }
}
