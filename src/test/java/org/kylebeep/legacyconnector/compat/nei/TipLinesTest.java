package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Dimension;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import org.junit.jupiter.api.Test;

/** A tooltip line that names a handler, and lines that only look like one. */
class TipLinesTest {
    private static final GuiDraw.ITooltipLineHandler HANDLER = new GuiDraw.ITooltipLineHandler() {
        @Override
        public Dimension getSize() {
            return new Dimension(10, 10);
        }

        @Override
        public void draw(int x, int y) {
        }
    };

    @Test
    void theHandlerIsFoundUntilTheTooltipIsDrawn() {
        String line = GuiDraw.TOOLTIP_HANDLER + GuiDraw.getTipLineId(HANDLER);
        assertSame(HANDLER, TipLines.handler(line));
        assertSame(HANDLER, TipLines.handler("\u00a77" + line));
        assertSame(HANDLER, TipLines.handler(line + GuiDraw.TOOLTIP_LINESPACE));
        assertNull(TipLines.handler(line + " of iron"));
        assertNull(TipLines.handler(GuiDraw.TOOLTIP_HANDLER + "99"));
        TipLines.drawn();
        assertNull(TipLines.handler(line));
    }

    @Test
    void textsStayTexts() {
        assertNull(TipLines.handler(null));
        assertNull(TipLines.handler(""));
        assertNull(TipLines.handler("\u00a77Iron Ingot"));
        assertNull(TipLines.handler("\u00a7x"));
        assertNull(TipLines.handler("\u00a7x99999999999"));
    }
}
