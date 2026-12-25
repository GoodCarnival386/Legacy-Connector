package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** An entity is not asked for its eye height from inside its own answer; another entity is, and the same one again afterwards. */
class EyeQuestions1201Test {
    @Test
    void anEntityIsAskedOnceAtATime() {
        // equal, but two objects
        String horse = new String("mount"), rider = new String("mount");
        assertTrue(EyeQuestions1201.begin(horse));
        assertFalse(EyeQuestions1201.begin(horse));
        assertTrue(EyeQuestions1201.begin(rider));
        assertFalse(EyeQuestions1201.begin(horse));
        EyeQuestions1201.end();
        assertTrue(EyeQuestions1201.begin(rider));
        EyeQuestions1201.end();
        EyeQuestions1201.end();
        assertTrue(EyeQuestions1201.begin(horse));
        EyeQuestions1201.end();
    }
}
