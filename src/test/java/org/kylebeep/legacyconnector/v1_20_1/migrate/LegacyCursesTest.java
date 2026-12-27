package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The curse questions through 1.20.1's methods: the game's answer without a hook, the hook's with one. */
class LegacyCursesTest {
    @Test
    void theGamesAnswerPassesAndAHooksCounts() {
        assertTrue(LegacyCurses.through(null, true, LegacyCurses::binding));
        assertFalse(LegacyCurses.through(null, false, LegacyCurses::vanishing));
        assertTrue(LegacyCurses.through(null, false, s -> LegacyCurses.binding(s) || true), "a hook that adds the curse");
        assertFalse(LegacyCurses.through(null, true, s -> !LegacyCurses.binding(s)), "a hook that lifts it");
        assertTrue(LegacyCurses.through(null, true, s -> !LegacyCurses.through(s, false, LegacyCurses::binding)), "one question inside another");
    }
}
