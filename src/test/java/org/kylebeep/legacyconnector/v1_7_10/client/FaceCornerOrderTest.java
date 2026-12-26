package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * The modern pipeline hands out a smoothly lit face's corner shades by the order of its corners. 1.7.10 started four of the six faces at another
 * corner than a modern model does, so every custom drawn full block (Artifice's limestone) had its shading turned.
 */
class FaceCornerOrderTest {
    /** The corners of a face as a modern model has them, from {@code low} to {@code high} on each axis; the fifth number tells them apart. */
    private static int[] modern(Direction dir, float low, float high) {
        int[] data = new int[32];
        for (int i = 0; i < 4; i++) {
            var at = FaceInfo.fromFacing(dir).getVertexInfo(i);
            int[] sides = {at.xFace, at.yFace, at.zFace};
            for (int axis = 0; axis < 3; axis++) {
                boolean max = Direction.from3DDataValue(sides[axis]).getAxisDirection() == Direction.AxisDirection.POSITIVE;
                data[i * 8 + axis] = Float.floatToRawIntBits(max ? high : low);
            }
            data[i * 8 + 4] = 100 + i;
        }
        return data;
    }

    private static int[] from(int[] data, int first, int step) {
        int[] out = new int[32];
        for (int i = 0; i < 4; i++) System.arraycopy(data, Math.floorMod(first + i * step, 4) * 8, out, i * 8, 8);
        return out;
    }

    @Test
    void aFaceStartsWhereAModernOneDoes() {
        for (Direction dir : Direction.values()) {
            for (float[] box : new float[][] {{0, 1}, {0, 0.5F}, {0.5F, 1}}) {
                int[] modern = modern(dir, box[0], box[1]);
                for (int first = 0; first < 4; first++) {
                    assertArrayEquals(modern, IsbrhQuads.inModernOrder(from(modern, first, 1), dir), dir + " started at " + first);
                }
            }
        }
    }

    @Test
    void aFaceSeenFromInsideKeepsItsWayRound() {
        for (Direction dir : Direction.values()) {
            int[] inside = from(modern(dir, 0, 1), 3, -1);
            assertSame(inside, IsbrhQuads.inModernOrder(inside, dir), dir.toString());
        }
    }

    @Test
    void aSlantedFaceIsLeftAlone() {
        int[] slanted = from(modern(Direction.UP, 0, 1), 1, 1);
        slanted[1] = Float.floatToRawIntBits(0.25F);
        assertSame(slanted, IsbrhQuads.inModernOrder(slanted, Direction.UP));
    }

    /** Two layers in one plane that start at different corners are cut along different diagonals and flicker: every face is put in order, lit smoothly or not. */
    @Test
    void theLayersOfOneFaceAreCutAlongOneDiagonal() {
        for (Direction dir : Direction.values()) {
            int[] base = IsbrhQuads.inModernOrder(from(modern(dir, 0, 1), 1, 1), dir), overlay = IsbrhQuads.inModernOrder(from(modern(dir, 0, 1), 2, 1), dir);
            assertArrayEquals(base, overlay, dir.toString());
        }
    }
}
