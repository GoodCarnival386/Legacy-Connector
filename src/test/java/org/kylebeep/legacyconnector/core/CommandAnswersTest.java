package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A player's command list goes out again only when the player may use other commands than it says. */
class CommandAnswersTest {
    @Test
    void onlyAnotherAnswerSendsTheListAgain() {
        CommandAnswers answers = new CommandAnswers();
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        assertFalse(answers.changed(one, Set.of("debug")), "the list of the join is out already");
        assertFalse(answers.changed(one, Set.of("debug")));
        assertTrue(answers.changed(one, Set.of("debug", "wireframe")), "a debug mode was switched on");
        assertFalse(answers.changed(one, Set.of("wireframe", "debug")));
        assertFalse(answers.changed(two, Set.of("debug", "wireframe")), "each player has an own list");
        assertTrue(answers.changed(one, Set.of("debug")), "and off again");
    }
}
