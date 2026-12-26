package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;
import org.junit.jupiter.api.Test;

class LeftClicksTest {
    @Test
    void onlyTheStartOfAClickIsPosted() {
        assertTrue(LeftClicks.posted1122(Action.START));
        assertTrue(LeftClicks.posted1710(Action.START, false));
        assertFalse(LeftClicks.posted1710(Action.START, true));
        for (Action later : new Action[] {Action.STOP, Action.ABORT, Action.CLIENT_HOLD}) {
            assertFalse(LeftClicks.posted1122(later), later.name());
            assertFalse(LeftClicks.posted1710(later, false), later.name());
        }
    }
}
