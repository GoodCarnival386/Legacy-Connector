package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.FontRuns;

/** Text an item draws in its mod's own font (tooltip, count) is not lit like the item before it (#293). */
class OwnFontLightTest {
    private static final class Font1710 extends legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer {
        final List<Boolean> lit = new ArrayList<>();
        boolean fails;

        @Override
        public int drawString(String text, int x, int y, int color, boolean shadow) {
            lit.add(RenderContext.isLightingEnabled());
            if (fails) throw new IllegalStateException("test");
            return x + 10;
        }

        @Override
        public int getStringWidth(String text) {
            return 10;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void textIsUnlitAndTheSwitchComesBack() throws ReflectiveOperationException {
        var old = new Font1710();
        LegacyFont1710 font = font(old);
        PoseStack pose = new PoseStack();
        RenderContext.beginWorld(pose, type -> null, 0, 0);
        try {
            for (boolean before : new boolean[] {true, false}) {
                RenderContext.setLighting(before);
                assertEquals(10, font.draw(List.of(new FontRuns.Run("a", null)), 0, 0, -1, true, new Matrix4f(), type -> null, 0));
                assertEquals(before, RenderContext.isLightingEnabled());
            }
            old.fails = true;
            RenderContext.setLighting(true);
            font.draw(List.of(new FontRuns.Run("a", null)), 0, 0, -1, true, new Matrix4f(), type -> null, 0);
            assertTrue(RenderContext.isLightingEnabled(), "also after a font that failed");
        } finally {
            RenderContext.setLighting(true);
            RenderContext.end();
        }
        assertEquals(3, old.lit.size());
        assertFalse(old.lit.contains(true));
    }

    /** Without the constructor: it asks the running game for its fonts. */
    private static LegacyFont1710 font(Font1710 old) throws ReflectiveOperationException {
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var font = (LegacyFont1710) ((sun.misc.Unsafe) field.get(null)).allocateInstance(LegacyFont1710.class);
        var legacy = LegacyFont1710.class.getDeclaredField("legacy");
        legacy.setAccessible(true);
        legacy.set(font, old);
        return font;
    }
}
