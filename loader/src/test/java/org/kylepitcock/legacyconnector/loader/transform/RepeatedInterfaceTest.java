package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Two legacy interfaces renamed to one leave the class with one entry of it (the JVM refuses a repeated interface with a ClassFormatError). */
class RepeatedInterfaceTest {
    @Test void aRepeatedInterfaceIsNamedOnce() {
        assertArrayEquals(new String[] {"a/Model", "b/Other"}, LegacyJarTransformer.distinct(new String[] {"a/Model", "b/Other", "a/Model"}));
    }

    @Test void othersKeepTheirOrder() {
        assertArrayEquals(new String[] {"b/B", "a/A"}, LegacyJarTransformer.distinct(new String[] {"b/B", "a/A"}));
        assertArrayEquals(new String[0], LegacyJarTransformer.distinct(new String[0]));
        assertNull(LegacyJarTransformer.distinct(null));
    }
}
