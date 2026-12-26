package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The place of Forge's hovering text on a screen of the size the mod names. */
class HoveringBoxTest {
    @Test
    void aWindowsOwnWidthPutsTheBoxBesideIt() {
        // Enchanting Plus on a 640x360 screen: its window is 206 wide and starts at 217, at most 199 pixels of text
        assertEquals(0, HoveringBox.wrapAt(150, 217, 206, 199));
        assertEquals(51, HoveringBox.left(150, false, 217, 206));
    }

    @Test
    void theBoxStaysAtTheMouseWhereItFits() {
        assertEquals(0, HoveringBox.wrapAt(80, 100, 400, -1));
        assertEquals(112, HoveringBox.left(80, false, 100, 400));
        assertEquals(88, HoveringBox.top(20, 100, 300));
        assertEquals(4, HoveringBox.top(20, 10, 300));
        assertEquals(276, HoveringBox.top(20, 295, 300));
    }

    @Test
    void textThatFitsOnNeitherSideIsWrapped() {
        assertEquals(284, HoveringBox.wrapAt(500, 100, 400, -1));
        assertEquals(112, HoveringBox.left(280, true, 100, 400));
        assertEquals(280, HoveringBox.wrapAt(500, 300, 400, -1));
        assertEquals(4, HoveringBox.left(280, true, 300, 400));
        assertEquals(60, HoveringBox.wrapAt(80, 10, 400, 60));
    }
}
