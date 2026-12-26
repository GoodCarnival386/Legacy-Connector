package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The same jars in another folder order are the same mod set: the second launch reuses the translations of the first. */
class ModSetOrderTest {
    @Test
    void theOrderOfTheJarsDoesNotCount() {
        byte[] a = {1, 2}, b = {(byte) 0x90, 0}, c = {1, 3};
        assertArrayEquals(LegacyModLocator.inFixedOrder(List.of(a, b, c)), LegacyModLocator.inFixedOrder(List.of(c, b, a)));
        assertFalse(Arrays.equals(LegacyModLocator.inFixedOrder(List.of(a, b)), LegacyModLocator.inFixedOrder(List.of(a, c))));
    }
}
