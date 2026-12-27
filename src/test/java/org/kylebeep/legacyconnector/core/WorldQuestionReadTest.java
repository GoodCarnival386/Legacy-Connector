package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The layer's part of level.dat is read once for each world a client opens, whichever NeoForge build reads it. */
class WorldQuestionReadTest {
    @Test
    void readByNeoForge() {
        WorldQuestion.opening();
        WorldQuestion.begin(); // CommonHooks.readAdditionalLevelSaveData ran
        assertFalse(WorldQuestion.unread());
    }

    @Test
    void notReadByNeoForge() {
        WorldQuestion.opening();
        assertTrue(WorldQuestion.unread());
        assertFalse(WorldQuestion.unread(), "the same opening, after a yes to the question");
        WorldQuestion.opening();
        assertTrue(WorldQuestion.unread(), "the next world");
    }
}
