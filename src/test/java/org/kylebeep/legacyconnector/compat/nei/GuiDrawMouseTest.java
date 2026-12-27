package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Point;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import org.junit.jupiter.api.Test;

class GuiDrawMouseTest {
    @Test
    void callbackReadsRecipeMouseAndCannotChangeItThroughReturnedPoint() {
        GuiDraw.mcc$withMousePosition(new Point(300, 200), () -> {
            Point recipeMouse = GuiDraw.mcc$withMousePosition(new Point(120, 36), () -> {
                Point mouse = GuiDraw.getMousePosition();
                mouse.translate(-5, -16);
                assertEquals(new Point(120, 36), GuiDraw.getMousePosition());
                return mouse;
            });
            assertEquals(new Point(115, 20), recipeMouse);
            assertEquals(new Point(300, 200), GuiDraw.getMousePosition());
            return null;
        });
    }

    /** A real CodeChickenLib works the position out from the pixels: every point has to come back as it was, whatever the window and the GUI scale (#293). */
    @Test
    void theRealLibrarysFormulaFindsTheSamePoint() {
        for (int[] window : new int[][] {{1920, 1009}, {1360, 697}, {854, 480}, {1921, 1011}}) {
            for (int scale = 1; scale <= 4; scale++) {
                int width = Math.ceilDiv(window[0], scale), height = Math.ceilDiv(window[1], scale);
                for (int at = 0; at < 176; at++) {
                    int x = legacyconnector.v1_7_10.org.lwjgl.input.Mouse.mcc$pixelX(at, width, window[0]);
                    int y = legacyconnector.v1_7_10.org.lwjgl.input.Mouse.mcc$pixelY(at, height, window[1]);
                    String where = window[0] + "x" + window[1] + " scale " + scale;
                    assertEquals(at, x * width / window[0], where);
                    if (at < height) assertEquals(at, height - y * height / window[1] - 1, where);
                }
            }
        }
    }

    @Test
    void failingCallbackRestoresPreviousMousePosition() {
        GuiDraw.mcc$withMousePosition(new Point(300, 200), () -> {
            assertThrows(IllegalStateException.class, () -> GuiDraw.mcc$withMousePosition(new Point(1, 2), () -> {
                assertEquals(new Point(1, 2), GuiDraw.getMousePosition());
                throw new IllegalStateException("Legacy callback failed");
            }));
            assertEquals(new Point(300, 200), GuiDraw.getMousePosition());
            return null;
        });
    }

}