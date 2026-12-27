package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which presses and releases of an old window the hosting screen turns into slot clicks. */
class WindowClicksTest {
    private final WindowClicks clicks = new WindowClicks();

    private boolean press(boolean passedOn, boolean hostOwned) {
        clicks.begin();
        if (passedOn) clicks.reached();
        return clicks.pressed(hostOwned);
    }

    private boolean release(boolean passedOn) {
        clicks.begin();
        if (passedOn) clicks.reached();
        return clicks.released();
    }

    @Test
    void anOrdinaryClickIsTheHosts() {
        assertTrue(press(true, false));
        assertTrue(release(true));
    }

    @Test
    void aPressTheWindowKeepsClicksNoSlot() {
        assertFalse(press(false, false));
        assertTrue(clicks.kept(), "what the window sends until the release is its own");
        assertFalse(release(false));
        assertFalse(clicks.kept());
        assertTrue(press(true, false), "the next press counts again");
    }

    @Test
    void theOriginalStillDropsACarriedStackOnTheReleaseTheWindowPassesOn() {
        assertFalse(press(false, false));
        assertTrue(release(true));
    }

    @Test
    void aClickTheHostTookOverIsEndedByTheHost() {
        assertTrue(press(false, true));
        assertTrue(release(false));
    }

    @Test
    void aReleaseKeptAfterAPassedPressStillEndsTheHostsDrag() {
        assertTrue(press(true, false));
        assertTrue(release(false));
    }
}
