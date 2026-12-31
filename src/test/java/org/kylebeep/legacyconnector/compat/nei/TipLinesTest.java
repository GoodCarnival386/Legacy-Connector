package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /** The game draws a line only when it knows the component, and only a client's setup tells it. */
    @Test
    void theClientSetupRegistersTheDrawnLines() throws java.io.IOException {
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        TipLines.register(bus);
        var factories = new java.util.HashMap<Class<? extends net.minecraft.world.inventory.tooltip.TooltipComponent>,
                java.util.function.Function<net.minecraft.world.inventory.tooltip.TooltipComponent,
                        net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent>>();
        bus.post(new net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent(factories));
        assertTrue(factories.containsKey(TipLines.Line.class));

        var setup = new org.objectweb.asm.tree.ClassNode();
        try (var in = TipLines.class.getResourceAsStream("/org/kylebeep/legacyconnector/v1_7_10/client/Client1710.class")) {
            new org.objectweb.asm.ClassReader(in).accept(setup, 0);
        }
        String owner = TipLines.class.getName().replace('.', '/');
        assertTrue(setup.methods.stream().filter(m -> m.name.equals("register")).flatMap(m -> java.util.stream.StreamSupport.stream(m.instructions.spliterator(), false))
                .anyMatch(i -> i instanceof org.objectweb.asm.tree.MethodInsnNode call && call.owner.equals(owner) && call.name.equals("register")));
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
