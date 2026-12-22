package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** A selection box shared by the cells of a multiblock belongs to the cell the ray meets it in. */
class MultiblockBoxCell1710Test {
    /** A hatch lid in the top eighth of y 64, over x 0..2 and z 0..2. */
    private static final AxisAlignedBB LID = AxisAlignedBB.getBoundingBox(0, 64.875, 0, 2, 65, 2);

    private static Vec3 v(double x, double y, double z) {
        return Vec3.createVectorHelper(x, y, z);
    }

    @Test
    void aCellAboveTheLidPointsAtTheLidsCell() {
        // straight down: the hit lies on the face between y 64 and y 65
        assertEquals(new BlockPos(0, 64, 0), LegacyBlockCore.cellOfHit(LID, v(0.5, 65, 0.5), v(0.5, 68, 0.5), v(0.5, 62, 0.5), new BlockPos(0, 65, 0)));
        assertEquals(new BlockPos(1, 64, 1), LegacyBlockCore.cellOfHit(LID, v(1.5, 65, 1.5), v(1.5, 68, 1.5), v(1.5, 62, 1.5), new BlockPos(1, 66, 1)));
    }

    @Test
    void theLidsOwnCellAndEmptyBoxesAnswerNothing() {
        assertNull(LegacyBlockCore.cellOfHit(LID, v(0.5, 65, 0.5), v(0.5, 68, 0.5), v(0.5, 62, 0.5), new BlockPos(0, 64, 0)));
        assertNull(LegacyBlockCore.cellOfHit(AxisAlignedBB.getBoundingBox(0, 0, 0, 0, 0, 0), v(0.5, 65, 0.5), v(0.5, 68, 0.5), v(0.5, 62, 0.5), new BlockPos(0, 65, 0)));
        assertNull(LegacyBlockCore.cellOfHit(LID, null, v(0.5, 68, 0.5), v(0.5, 62, 0.5), new BlockPos(0, 65, 0)));
    }
}
