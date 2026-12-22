package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A door of several blocks (MalisisDoors' rusty hatch, 2x3x2 cells) answers one box from each of them: a flat lid in one layer of its cells. */
class WholeSelection1710Test {
    private static final AxisAlignedBB LID = AxisAlignedBB.getBoundingBox(10, 65, 20, 12, 65.125, 22);

    @Test void theLidIsTheTargetThroughACellBelowIt() {
        var shape = LegacyBlockCore.wholeSelection(LID, new BlockPos(10, 63, 20), new Vec3(10.5, 62, 20.5), new Vec3(10.5, 67, 20.5));
        assertEquals(new AABB(0, 2, 0, 2, 2.125, 2), shape.bounds());
        var hit = shape.clip(new Vec3(10.5, 62, 20.5), new Vec3(10.5, 67, 20.5), new BlockPos(10, 63, 20));
        assertEquals(65, hit.getLocation().y, 1e-6);
        assertEquals(new BlockPos(10, 63, 20), hit.getBlockPos(), "the clicked cell is the one the look went through, as in 1.7.10");
    }

    @Test void theLidIsOutlinedWholeFromItsOwnCell() {
        var shape = LegacyBlockCore.wholeSelection(LID, new BlockPos(11, 65, 21), new Vec3(11.5, 68, 21.5), new Vec3(11.5, 63, 21.5));
        assertEquals(new AABB(-1, 0, -1, 1, 0.125, 1), shape.bounds());
    }

    @Test void aLookPastTheLidOrABoxInsideItsCellKeepsTheOrdinaryShape() {
        assertNull(LegacyBlockCore.wholeSelection(LID, new BlockPos(10, 63, 20), new Vec3(10.5, 63.5, 18), new Vec3(10.5, 63.5, 25)));
        assertNull(LegacyBlockCore.wholeSelection(AxisAlignedBB.getBoundingBox(10.25, 65, 20.25, 10.75, 65.5, 20.75), new BlockPos(10, 65, 20),
                new Vec3(10.5, 68, 20.5), new Vec3(10.5, 63, 20.5)));
        assertNull(LegacyBlockCore.wholeSelection(AxisAlignedBB.getBoundingBox(0, 0, 0, 0, 0, 0), new BlockPos(10, 65, 20),
                new Vec3(10.5, 68, 20.5), new Vec3(10.5, 63, 20.5)), "an empty selection box");
    }
}
