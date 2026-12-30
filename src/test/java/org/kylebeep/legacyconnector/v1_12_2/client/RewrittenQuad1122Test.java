package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 drew a quad's array at every call: a mod that writes another fluid's texture into the same quad sees that one drawn. */
class RewrittenQuad1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void newVerticesInTheSameArrayAreDrawn() {
        int[] data = new int[28];
        for (int v = 0; v < 4; v++) data[v * 7 + 4] = Float.floatToRawIntBits(0.25F);
        var quad = new BakedQuad(data, -1, EnumFacing.NORTH, null);
        var first = Quads1122.toModern(quad);
        assertSame(first, Quads1122.toModern(quad), "nothing changed: converted once");
        for (int v = 0; v < 4; v++) data[v * 7 + 4] = Float.floatToRawIntBits(0.5F);
        var second = Quads1122.toModern(quad);
        assertNotSame(first, second);
        assertEquals(0.5F, Float.intBitsToFloat(second.getVertices()[4]));
        assertEquals(0.25F, Float.intBitsToFloat(first.getVertices()[4]));
    }

    @Test
    void anotherAlphaAtEveryCornerIsDrawn() {
        int[] data = new int[28];
        for (int v = 0; v < 4; v++) data[v * 7 + 3] = 0xFFFFFFFF;
        var quad = new BakedQuad(data, -1, EnumFacing.NORTH, null);
        assertEquals(0xFFFFFFFF, Quads1122.toModern(quad).getVertices()[3]);
        for (int alpha = 0xFE; alpha >= 0; alpha--) {
            int color = alpha << 24 | 0xFFFFFF;
            for (int v = 0; v < 4; v++) data[v * 7 + 3] = color;
            assertEquals(color, Quads1122.toModern(quad).getVertices()[3], "alpha " + alpha);
        }
    }
}
