package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.client.DepthBlits.Storage;

/** Which depth and stencil copies are drawn instead of left to glBlitFramebuffer, and which pixel each of them reads. The copy itself needs a graphics driver. */
class DepthBlitsTest {
    private static final int DEPTH = 256, STENCIL = 1024, COLOUR = 16384, NEAREST = 9728, LINEAR = 9729, UNORM = 35863, FLOAT = 5126;
    /** The main target's storages (NeoForge's RenderTarget.createBuffers: unsized, which drivers make 24 or 32 bits, and GL_DEPTH32F_STENCIL8). */
    private static final Storage PLAIN = new Storage(24, UNORM, 0), PLAIN_REAL = new Storage(32, FLOAT, 0), WITH_STENCIL = new Storage(32, FLOAT, 8);
    /** What 1.7.10 and 1.12.2 gave the game's framebuffer, and mods theirs. */
    private static final Storage OLD = new Storage(24, UNORM, 0), OLD_STENCIL = new Storage(24, UNORM, 8);

    private static int drawn(int mask, Storage from, Storage to) {
        return DepthBlits.drawn(mask, NEAREST, from, from.stencil() != 0, to, to.stencil() != 0);
    }

    @Test
    void depthOfAnotherFormatIsDrawnBothWays() {
        for (Storage game : new Storage[] {PLAIN_REAL, WITH_STENCIL}) for (Storage mod : new Storage[] {OLD, OLD_STENCIL}) {
            assertEquals(DEPTH, drawn(DEPTH, game, mod));
            assertEquals(DEPTH, drawn(DEPTH, mod, game));
        }
        assertEquals(DEPTH, drawn(DEPTH, PLAIN, WITH_STENCIL), "a target made before the main one got its stencil");
    }

    @Test
    void equalFormatsAreLeftToTheDriver() {
        for (Storage s : new Storage[] {PLAIN, PLAIN_REAL, WITH_STENCIL, OLD, OLD_STENCIL}) assertEquals(0, drawn(DEPTH | STENCIL | COLOUR, s, s));
        assertEquals(0, drawn(DEPTH, PLAIN, OLD));
    }

    @Test
    void aStencilIsCopiedWhereBothHaveOne() {
        assertEquals(DEPTH | STENCIL, drawn(DEPTH | STENCIL, WITH_STENCIL, OLD_STENCIL));
        assertEquals(STENCIL, drawn(STENCIL | COLOUR, OLD_STENCIL, WITH_STENCIL));
        assertEquals(DEPTH, drawn(DEPTH | STENCIL, WITH_STENCIL, OLD));
        assertEquals(0, drawn(STENCIL, WITH_STENCIL, OLD));
        // a storage with a stencil that hangs on the depth attachment only
        assertEquals(DEPTH, DepthBlits.drawn(DEPTH | STENCIL, NEAREST, WITH_STENCIL, true, OLD_STENCIL, false));
    }

    @Test
    void whatNoBlitDoesStaysTheDrivers() {
        assertEquals(0, drawn(COLOUR, WITH_STENCIL, OLD));
        assertEquals(0, drawn(DEPTH, WITH_STENCIL, Storage.NONE));
        assertEquals(0, drawn(DEPTH, Storage.NONE, WITH_STENCIL));
        assertEquals(0, DepthBlits.drawn(DEPTH, LINEAR, WITH_STENCIL, true, OLD, false), "depth cannot be filtered");
    }

    @Test
    void storagesHaveTheirSizedFormat() {
        assertEquals(33189, new Storage(16, UNORM, 0).format());
        assertEquals(33190, OLD.format());
        assertEquals(33191, new Storage(32, UNORM, 0).format());
        assertEquals(36012, PLAIN_REAL.format());
        assertEquals(35056, OLD_STENCIL.format());
        assertEquals(36013, WITH_STENCIL.format());
        assertEquals(0, new Storage(0, 0, 8).format());
    }

    private static int pixel(float[] axis, int destination) {
        return (int) Math.floor((destination + 0.5F - axis[0]) * axis[1] + axis[2]);
    }

    @Test
    void everyPixelReadsTheOneABlitReads() {
        float[] same = DepthBlits.axis(10, 20, 30, 40);
        assertArrayEquals(new int[] {0, 9}, new int[] {pixel(same, 30), pixel(same, 39)});
        float[] half = DepthBlits.axis(0, 100, 0, 50);
        assertArrayEquals(new int[] {1, 99}, new int[] {pixel(half, 0), pixel(half, 49)});
        float[] turned = DepthBlits.axis(0, 10, 10, 0);
        assertArrayEquals(new int[] {9, 0}, new int[] {pixel(turned, 0), pixel(turned, 9)});
        float[] turnedSource = DepthBlits.axis(20, 10, 0, 10);
        assertArrayEquals(new int[] {9, 0}, new int[] {pixel(turnedSource, 0), pixel(turnedSource, 9)});
    }
}
