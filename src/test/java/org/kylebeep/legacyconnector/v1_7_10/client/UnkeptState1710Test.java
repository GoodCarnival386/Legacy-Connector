package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What a baked display list cannot follow: a list is written out again while it is on, and one that sets it itself is never baked. */
class UnkeptState1710Test {
    private static final int GL_FOG_COORD = 0x8451;

    private static Map<String, Runnable> switches() {
        Map<String, Runnable> all = new TreeMap<>();
        all.put("clip plane", () -> RenderContext.mcc$clipEnable(5, true));
        all.put("colour sum", () -> {
            RenderContext.mcc$secondaryColor(0, 0, 1);
            RenderContext.mcc$colorSum(true);
        });
        all.put("stipple", () -> RenderContext.mcc$polygonStipple(true));
        all.put("fog coordinate", () -> RenderContext.mcc$fogSource(GL_FOG_COORD));
        all.put("edge flag", () -> RenderContext.immediate().edge(false));
        return all;
    }

    /** Values that show only once the caller or the list switches their use on. */
    private static Map<String, Runnable> values() {
        Map<String, Runnable> all = new TreeMap<>();
        all.put("plane", () -> RenderContext.mcc$clipPlane(0, 0, 1, 0, 3));
        all.put("last plane", () -> RenderContext.mcc$clipPlane(5, 0, 1, 0, 3));
        all.put("secondary colour", () -> RenderContext.mcc$secondaryColor(0, 0, 0.5F));
        all.put("fog coordinate's value", () -> RenderContext.mcc$fogCoord(7));
        all.put("last row of the stipple", () -> {
            int[] rows = new int[32];
            java.util.Arrays.fill(rows, -1);
            rows[31] = -2;
            RenderContext.mcc$stipplePattern(rows);
        });
        return all;
    }

    @AfterEach
    void off() {
        for (int i = 0; i < 6; i++) {
            RenderContext.mcc$clipEnable(i, false);
            RenderContext.mcc$clipPlane(i, 0, 0, 0, 0);
        }
        RenderContext.mcc$colorSum(false);
        RenderContext.mcc$secondaryColor(0, 0, 0);
        RenderContext.mcc$polygonStipple(false);
        int[] rows = new int[32];
        java.util.Arrays.fill(rows, -1);
        RenderContext.mcc$stipplePattern(rows);
        RenderContext.mcc$fogSource(0);
        RenderContext.mcc$fogCoord(0);
        RenderContext.immediate().edge(true);
        RenderContext.state().bakeOwn = false;
    }

    @Test
    void noKeptDrawingWhileOneOfThemIsOn() {
        assertFalse(RenderContext.unkept());
        switches().forEach((name, on) -> {
            on.run();
            assertTrue(RenderContext.unkept(), name);
            off();
            assertFalse(RenderContext.unkept(), name + " off again");
        });
    }

    @Test
    void aListThatSetsOneIsNotBakedAndLeavesTheCallersState() {
        RenderContext.beginWorld(new PoseStack(), type -> null, 0, 0);
        try {
            assertFalse(own(() -> RenderContext.setColorAfterBake(new float[] {1, 1, 1, 1})), "a list without any of them");
            switches().forEach((name, on) -> assertTrue(own(on), name));
            values().forEach((name, set) -> assertTrue(own(set), name));
            // set to what it was already: the caller may have another value at the next call
            assertTrue(own(() -> RenderContext.mcc$secondaryColor(0, 0, 0)), "the same value");
            assertFalse(own(() -> {
                RenderContext.pushAttrib(0xFFFFF);
                RenderContext.popAttrib();
            }), "only the caller's values put back");
            assertTrue(own(() -> {
                RenderContext.pushAttrib(0xFFFFF);
                RenderContext.mcc$secondaryColor(1, 0, 0);
                RenderContext.popAttrib();
            }), "set between push and pop");
        } finally {
            RenderContext.end();
        }
    }

    private static boolean own(Runnable list) {
        RenderContext.State s = RenderContext.state();
        RenderContext.BakeState before = RenderContext.bakeStateNow(s, s.frames.peek());
        RenderContext.BakeRun run = RenderContext.beginBake(type -> null, null);
        boolean own;
        try {
            list.run();
            own = run.ownState();
        } finally {
            RenderContext.endBake(run, before);
        }
        assertFalse(RenderContext.unkept(), "left on");
        assertEquals(0, s.clipMask);
        for (float[] plane : s.clipPlanes) assertArrayEquals(new float[4], plane);
        assertArrayEquals(new float[3], s.secondary);
        assertEquals(0, s.fogAt);
        assertEquals(-1, s.stippleRows[31]);
        assertFalse(s.colorSum || s.polygonStipple || s.fogCoord);
        return own;
    }
}
