package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The cloud faces against values worked out from 1.12.2's RenderGlobal. */
class CloudMesh1122Test {
    private static List<float[]> fancy(float height) {
        List<float[]> out = new ArrayList<>();
        // 18 blocks and 400 ticks of drift: (18 + 12) / 12 = 2.5 texels
        CloudMesh1122.fancy((x, y, z, u, v, r, g, b) -> out.add(new float[] {x, y, z, u, v, r, g, b}), 18.0, 2.04, 400.0, height, 1.0F, 0.5F, 0.25F);
        return out;
    }

    @Test
    void theSheetReaches256BlocksAndDrifts() {
        List<float[]> out = new ArrayList<>();
        CloudMesh1122.fast((x, y, z, u, v, r, g, b) -> out.add(new float[] {x, y, z, u, v, r, g, b}), 0.0, 0.0, 1000.0, 78.33F, 1.0F, 1.0F, 1.0F);
        assertEquals(16 * 16 * 4, out.size());
        assertArrayEquals(new float[] {-256, 78.33F, -224, (-256 + 30) / 2048F, -224 / 2048F, 1, 1, 1}, out.get(0), 1.0E-5F);
        assertArrayEquals(new float[] {256, 78.33F, 224, (256 + 30) / 2048F, 224 / 2048F, 1, 1, 1}, out.get(out.size() - 2), 1.0E-5F);
    }

    @Test
    void fromBelowOnlyTheUndersidesAndTheFacingSides() {
        List<float[]> out = fancy(78.33F);
        // 64 undersides; of the 8 rows along an axis, 5 (0 to 4) have the near sides and 5 (-3 to 1) the far ones, 8 texels each
        assertEquals((64 + 2 * (5 * 8 + 5 * 8) * 8) * 4, out.size());
        float[] first = out.get(0);
        // z: 2.04 / 12 + 0.33 = 0.5
        assertArrayEquals(new float[] {-24.5F, 78.33F, -16.5F, (-24 + 2) / 256F, -16 / 256F, 0.7F, 0.35F, 0.175F}, first, 1.0E-5F);
    }

    @Test
    void insideThemBothFacesAndFromAboveOnlyTheTops() {
        assertEquals(fancy(78.33F).size() + 64 * 4, fancy(0.0F).size());
        List<float[]> above = fancy(-20.0F);
        assertEquals(fancy(78.33F).size(), above.size());
        assertEquals(-16.0F - 1.0F / 1024.0F, above.get(0)[1], 1.0E-5F);
        assertEquals(1.0F, above.get(0)[5]);
    }

    @Test
    void theSidesShowTheirTexelsMiddle() {
        for (float[] c : fancy(0.0F)) {
            if (Math.abs(c[5] - 0.9F) > 1.0E-6F) continue;
            float texel = c[3] * 256F;
            assertEquals(0.5F, texel - (float) Math.floor(texel), 1.0E-4F);
        }
    }

    /** Kept clouds are moved by the matrix: that gives the corners of clouds made for the camera. */
    @Test
    void theStillCloudsMovedAreTheOnesMadeForTheCamera() {
        for (float height : new float[] {78.33F, 0.0F, -20.0F}) {
            var at = CloudMesh1122.Place.of(18.0, 2.04, 400.0, height);
            List<float[]> still = new ArrayList<>();
            CloudMesh1122.still((x, y, z, u, v, r, g, b) -> still.add(new float[] {x - at.partX(), y + height, z - at.partZ(), u, v, r, g, b}), at, 1.0F, 0.5F, 0.25F);
            List<float[]> made = fancy(height);
            assertEquals(made.size(), still.size());
            for (int i = 0; i < made.size(); i++) assertArrayEquals(made.get(i), still.get(i), 1.0E-4F);
        }
    }

    @Test
    void aMeshIsMadeWhenItsCloudsComeASecondTime() {
        List<String> gone = new ArrayList<>();
        var meshes = new KeptClouds1122.Meshes<String>(gone::add);
        var first = KeptClouds1122.Key.of(CloudMesh1122.Place.of(18.0, 2.04, 400.0, 78.33F), 1.0F, 1.0F, 1.0F);
        // half a block on, in the same texel, and a colour that is written as the same
        var same = KeptClouds1122.Key.of(CloudMesh1122.Place.of(18.5, 2.04, 401.0, 78.4F), 1.0F, 1.0F, 1.0F);
        assertEquals(first, same);
        assertEquals(null, meshes.get(first, () -> "a"));
        assertEquals("a", meshes.get(same, () -> "a"));
        assertEquals("a", meshes.get(first, () -> "b"));
        for (int i = 1; i <= KeptClouds1122.MAX; i++) {
            var next = KeptClouds1122.Key.of(CloudMesh1122.Place.of(18.0 + 12 * i, 2.04, 400.0, 78.33F), 1.0F, 1.0F, 1.0F);
            assertEquals(null, meshes.get(next, () -> "never"));
        }
        assertEquals(List.of("a"), gone);
    }
}
