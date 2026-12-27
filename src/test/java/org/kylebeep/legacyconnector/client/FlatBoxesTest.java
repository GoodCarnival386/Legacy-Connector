package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

class FlatBoxesTest {
    /** The z of each face's corners, by the z of its normal. */
    private static Map<Float, Float> faces(int depth) {
        Map<Float, Float> out = new HashMap<>();
        VertexConsumer sink = new VertexConsumer() {
            private float z;

            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                this.z = z * 16;
                return this;
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float n) {
                out.put(n, z);
                return this;
            }
        };
        FlatBoxes.cube(16, 16, -4, 0, -2, 10, 13, depth, 0, false, 64, 32).compile(new PoseStack().last(), sink, 0, 0, -1);
        return out;
    }

    @Test
    void theFacesOfAFlatBoxStandApartEachOnItsOwnSide() {
        Map<Float, Float> flat = faces(0);
        assertEquals(2, flat.size(), "only the two faces with an area: " + flat);
        assertEquals(-2 - FlatBoxes.APART, flat.get(-1.0F), 1e-5);
        assertEquals(-2 + FlatBoxes.APART, flat.get(1.0F), 1e-5);
    }

    @Test
    void aFullBoxIsLeftAsItIs() {
        Map<Float, Float> box = faces(3);
        assertEquals(-2, box.get(-1.0F), 1e-6);
        assertEquals(1, box.get(1.0F), 1e-6);
        assertNull(FlatBoxes.flatAxis(1, 2, 3));
        assertNull(FlatBoxes.flatAxis(0, 0, 3));
        assertEquals(Direction.Axis.Y, FlatBoxes.flatAxis(4, 0, 4));
    }
}
