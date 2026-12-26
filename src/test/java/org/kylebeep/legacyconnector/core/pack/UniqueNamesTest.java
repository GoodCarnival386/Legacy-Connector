package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UniqueNamesTest {
    @Test
    void theNextOnesAreNumberedAndANameThatLooksNumberedIsKept() {
        var names = new UniqueNames();
        assertEquals("a", names.of("mod", "a"));
        assertEquals("a_2", names.of("mod", "a"));
        assertEquals("a", names.of("other", "a"));
        assertEquals("a_3", names.of("mod", "a_3"));
        assertEquals("a_4", names.of("mod", "a"));
        assertEquals("a_2_2", names.of("mod", "a_2"));
    }

    @Test
    void aHundredThousandOfOneNameTakeNoTime() {
        var names = new UniqueNames();
        String last = null;
        long start = System.nanoTime();
        for (int i = 0; i < 130321; i++) last = names.of("mod", "shapeless/peat");
        assertEquals("shapeless/peat_130321", last);
        org.junit.jupiter.api.Assertions.assertTrue(System.nanoTime() - start < 5_000_000_000L);
    }
}
