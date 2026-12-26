package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.PrimitiveIterator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TextureNamesTest {
    @Test
    void nameOneIsLeftToTheGame() {
        PrimitiveIterator.OfInt driver = IntStream.of(1, 7, 8).iterator();
        assertEquals(7, TextureNames.next(driver::nextInt));
        assertEquals(8, TextureNames.next(driver::nextInt));
    }
}
