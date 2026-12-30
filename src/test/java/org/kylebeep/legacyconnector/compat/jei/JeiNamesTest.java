package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** EMI leaves out the JEI plugins and categories of a mod that has an EMI plugin, as this layer does. */
class JeiNamesTest {
    private static String with(String... mods) {
        return JeiNames.namespace(Set.of(mods)::contains);
    }

    @Test
    void besideTheRealJeiEmiMustNotKnowTheName() {
        assertNotEquals("legacyconnector", with("jei", "emi"));
    }

    @Test
    void whereNothingIsLeftOutTheNameStays() {
        assertEquals("legacyconnector", with("jei"));
        assertEquals("legacyconnector", with("emi"));
        assertEquals("legacyconnector", with("emi", "jei", "toomanyrecipeviewers"));
    }
}
