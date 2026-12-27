package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.pack.GeneratedTranslations;

/** What asks a stack for its translation key (search, tooltips of other mods) finds the subtype's name, as {@code getName} does. */
class SubtypeKeysB173Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void eachSubtypeHasAKeyWithItsText() {
        String red = ItemCallbacksB173.subtypeKey("item.somemod.gem", 1, "Red Gem"), blue = ItemCallbacksB173.subtypeKey("item.somemod.gem", 300, "Blue Gem");
        assertNotEquals(red, blue);
        assertEquals("Red Gem", GeneratedTranslations.get("en_US", red));
        assertEquals("Blue Gem", GeneratedTranslations.get("en_US", blue));
        // a mod that names it later wins
        ItemCallbacksB173.subtypeKey("item.somemod.gem", 1, "Ruby");
        assertEquals("Ruby", GeneratedTranslations.get("en_US", red));
    }
}
