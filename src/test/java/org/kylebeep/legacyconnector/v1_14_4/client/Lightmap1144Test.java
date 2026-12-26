package org.kylebeep.legacyconnector.v1_14_4.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** A dimension's getLightmapColors, in both shapes, changes the texel it is given. */
class Lightmap1144Test {
    static class Old {
        public void getLightmapColors(float partialTicks, float sun, float sky, float block, float[] colours) {
            colours[0] = sun;
            colours[1] = sky;
            colours[2] = block;
        }
    }

    static class Later {
        public void getLightmapColors(float partialTicks, float sun, float sky, float block, Vector3f colours) {
            colours.mul(0.5F);
        }
    }

    @Test
    void bothShapes() {
        Vector3f colours = new Vector3f(1, 1, 1);
        DimensionSky1144.lightmapOf(new Old(), 0, 0.25F, 0.5F, 0.75F, colours);
        assertEquals(new Vector3f(0.25F, 0.5F, 0.75F), colours);
        DimensionSky1144.lightmapOf(new Later(), 0, 0, 0, 0, colours);
        assertEquals(new Vector3f(0.125F, 0.25F, 0.375F), colours);
        DimensionSky1144.lightmapOf(new Object(), 0, 0, 0, 0, colours);
        assertEquals(new Vector3f(0.125F, 0.25F, 0.375F), colours);
    }
}
