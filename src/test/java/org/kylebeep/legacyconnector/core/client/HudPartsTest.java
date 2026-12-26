package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.client.HudParts.State;

/** Which HUD elements have events: those Forge's {@code GuiIngameForge.renderGameOverlay} (1.7.10 to 1.16.5) drew in that state of the game. */
class HudPartsTest {
    private static final Set<String> BARS = Set.of("HEALTH", "ARMOR", "FOOD", "HEALTHMOUNT", "AIR", "JUMPBAR", "EXPERIENCE", "HOTBAR");

    private static Set<String> drawn(boolean hearts, boolean mount, boolean jump) {
        State state = new State(hearts, mount, jump, false, false, true, false);
        Set<String> out = new TreeSet<>(BARS);
        out.removeIf(element -> !state.draws(element));
        return out;
    }

    private static Set<String> set(String... elements) {
        return new TreeSet<>(Arrays.asList(elements));
    }

    @Test
    void theBarsForgeDrewArePosted() {
        assertEquals(set("HEALTH", "ARMOR", "FOOD", "AIR", "EXPERIENCE", "HOTBAR"), drawn(true, false, false), "on foot in survival");
        assertEquals(set("HEALTH", "ARMOR", "HEALTHMOUNT", "AIR", "JUMPBAR", "HOTBAR"), drawn(true, true, true), "on a horse in survival");
        assertEquals(set("HEALTH", "ARMOR", "HEALTHMOUNT", "AIR", "EXPERIENCE", "HOTBAR"), drawn(true, true, false), "on a pig in survival");
        assertEquals(set("EXPERIENCE", "HOTBAR"), drawn(false, false, false), "creative");
        assertEquals(set("JUMPBAR", "HOTBAR"), drawn(false, true, true), "on a horse in creative");
    }

    @Test
    void whatIsShownOnlySometimesHasNoEventsOtherwise() {
        State quiet = new State(true, false, false, false, false, false, true);
        for (String element : new String[] {"PLAYER_LIST", "DEBUG", "VIGNETTE", "PORTAL"}) assertFalse(quiet.draws(element), element);
        State open = new State(true, false, false, true, true, true, false);
        for (String element : new String[] {"PLAYER_LIST", "DEBUG", "VIGNETTE", "PORTAL"}) assertTrue(open.draws(element), element);
    }

    @Test
    void theLevelNumberIsHiddenForOneFrame() {
        HudParts.newFrame();
        assertFalse(HudParts.levelHidden());
        HudParts.hideLevel();
        assertTrue(HudParts.levelHidden());
        HudParts.newFrame();
        assertFalse(HudParts.levelHidden());
    }
}
