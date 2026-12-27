package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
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

    /** A button another mod put on the hosting screen. */
    private static final class Widget implements GuiEventListener {
        int presses, releases;

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            if (x > 10) return false;
            presses++;
            return true;
        }

        @Override
        public boolean mouseReleased(double x, double y, int button) {
            releases++;
            return true;
        }

        @Override
        public void setFocused(boolean focused) {}

        @Override
        public boolean isFocused() {
            return false;
        }
    }

    private static final class Host extends AbstractContainerEventHandler {
        final Widget widget = new Widget();

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(widget);
        }
    }

    @Test
    void aPressTheWindowKeepsStillReachesOtherModsWidgets() {
        Host host = new Host();
        WindowClicks.pressOthers(host, 50, 5, 0);
        WindowClicks.releaseOthers(host, 50, 5, 0);
        assertEquals(0, host.widget.presses + host.widget.releases, "beside it");
        WindowClicks.pressOthers(host, 5, 5, 0);
        assertTrue(host.isDragging());
        WindowClicks.releaseOthers(host, 5, 5, 0);
        assertEquals(1, host.widget.presses);
        assertEquals(1, host.widget.releases);
        assertFalse(host.isDragging());
    }
}
