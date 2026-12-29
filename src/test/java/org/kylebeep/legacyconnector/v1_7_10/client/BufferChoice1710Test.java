package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Which push keeps the buffer that was read from or drawn to before {@code glReadBuffer} and {@code glDrawBuffer}. */
class BufferChoice1710Test {
    private static final int PIXEL_MODE = 0x20, COLOR_BUFFER = 0x4000;

    @AfterEach
    void reset() {
        while (RenderContext.mcc$savedBuffers(false) != null || RenderContext.mcc$savedBuffers(true) != null) RenderContext.popAttrib();
    }

    @Test
    void theFirstChoiceOfABufferIsKeptByTheInnermostPushThatSavesIt() {
        assertNull(RenderContext.mcc$savedBuffers(false));
        RenderContext.pushAttrib(PIXEL_MODE);
        RenderContext.Buffers outer = RenderContext.mcc$savedBuffers(false);
        assertNull(RenderContext.mcc$savedBuffers(true), "the buffer drawn to belongs to GL_COLOR_BUFFER_BIT");
        RenderContext.pushAttrib(COLOR_BUFFER);
        assertSame(outer, RenderContext.mcc$savedBuffers(false));
        outer.keep(false, 3, GL11.GL_BACK);
        outer.keep(false, 3, GL11.GL_FRONT);
        assertArrayEquals(new int[] {GL11.GL_BACK}, outer.was(false, 3));
        assertNull(outer.was(false, 4), "another framebuffer has its own");
        assertFalse(outer.changed(true));
        RenderContext.popAttrib();
        assertSame(outer, RenderContext.mcc$savedBuffers(false));
        outer.keep(false, 3, GL11.GL_FRONT);
        assertArrayEquals(new int[] {GL11.GL_BACK}, outer.was(false, 3));
        RenderContext.pushAttrib(PIXEL_MODE);
        assertNotSame(outer, RenderContext.mcc$savedBuffers(false));
    }

    @Test
    void severalBuffersAreKeptAtOnce() {
        RenderContext.Buffers buffers = new RenderContext.Buffers();
        buffers.keep(true, 3, 0x8CE0, 0, 0x8CE2);
        buffers.keep(true, 3, 0x8CE1);
        assertArrayEquals(new int[] {0x8CE0, 0, 0x8CE2}, buffers.was(true, 3));
        assertNull(buffers.was(false, 3));
        assertArrayEquals(new int[] {0x8CE0, 0, 0x8CE2}, RenderContext.withoutUnusedEnd(new int[] {0x8CE0, 0, 0x8CE2, 0, 0}));
        assertArrayEquals(new int[] {0}, RenderContext.withoutUnusedEnd(new int[] {0, 0, 0}), "nothing is drawn");
    }
}
