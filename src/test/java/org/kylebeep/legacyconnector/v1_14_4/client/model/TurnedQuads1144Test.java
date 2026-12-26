package org.kylebeep.legacyconnector.v1_14_4.client.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A quad a 1.13.2 or 1.14.4 mod starts at another corner is shaded as the face it is: Forge's light pipeline went by each corner's place. */
class TurnedQuads1144Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** One corner after the other in 1.14.4's 7 ints, starting at {@code first}. */
    private static int[] face(Direction dir, int first) {
        int[] data = new int[28];
        for (int i = 0; i < 4; i++) {
            var at = FaceInfo.fromFacing(dir).getVertexInfo((first + i) % 4);
            int[] sides = {at.xFace, at.yFace, at.zFace};
            for (int axis = 0; axis < 3; axis++) data[i * 7 + axis] = Float.floatToRawIntBits(
                    Direction.from3DDataValue(sides[axis]).getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
            data[i * 7 + 4] = 100 + (first + i) % 4;
        }
        return data;
    }

    @Test
    void theFirstCornerIsTheModernOne() {
        for (Direction dir : Direction.values()) {
            int[] modern = Quads1144.create(face(dir, 0), -1, dir, null, true, DefaultVertexFormat.BLOCK).getVertices();
            for (int first = 1; first < 4; first++) assertArrayEquals(modern,
                    Quads1144.create(face(dir, first), -1, dir, null, true, DefaultVertexFormat.BLOCK).getVertices(), dir + " started at " + first);
        }
    }
}
