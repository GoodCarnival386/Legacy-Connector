package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A slope of a mod: it rises from its west edge to its east edge, in a block at 10, 64, 10. */
class OwnBoxShapeTest {
    private static final BlockPos POS = new BlockPos(10, 64, 10);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The ground under a box: as high as its east side is far into the slope. */
    private static double height(double east) {
        return 64 + Math.max(0, Math.min(1, east - 10));
    }

    private static double slope(Direction.Axis axis, AABB other, double by) {
        if (other.maxZ <= 10 || other.minZ >= 11 || other.minX >= 11) return by;
        return switch (axis) {
            case Y -> by < 0 && other.maxX > 10 && other.minY >= height(other.maxX) - 1.0E-9 ? Math.max(by, height(other.maxX) - other.minY) : by;
            case X -> by > 0 && other.minY < 65 ? Math.min(by, Math.max(0, 10 + (other.minY - 64) - other.maxX)) : by;
            case Z -> by;
        };
    }

    private static final VoxelShape SLOPE = OwnBoxShape.of(Shapes.block(), POS, OwnBoxShapeTest::slope).move(10, 64, 10);

    private static AABB walker(double x, double y) {
        return new AABB(x - 0.3, y, 10.2, x + 0.3, y + 1.8, 10.8);
    }

    @Test
    void theBoxStopsAtItsOwnSurface() {
        assertEquals(-0.6, SLOPE.collide(Direction.Axis.Y, walker(10.1, 65), -2), 1.0E-9);
        assertEquals(-0.3, SLOPE.collide(Direction.Axis.Y, walker(10.4, 65), -2), 1.0E-9);
        assertEquals(new AABB(POS), SLOPE.bounds());
        assertEquals(0.0, SLOPE.collide(Direction.Axis.Y, walker(10.1, 65), 1.0E-9));
        // moved away and back it is the same
        assertEquals(-0.6, SLOPE.move(3, 0, 0).move(-3, 0, 0).collide(Direction.Axis.Y, walker(10.1, 65), -2), 1.0E-9);
        // elsewhere it asks from there
        assertEquals(-0.6, SLOPE.move(3, 5, 0).collide(Direction.Axis.Y, walker(13.1, 70), -2), 1.0E-9);
    }

    /** Up by the whole step, forward, and down onto the slope: not onto the edge of its bounds. */
    @Test
    void aStepUpEndsOnTheSlope() {
        var from = walker(9.7, 64);
        var by = new Vec3(0.2, -0.08, 0);
        var up = OwnBoxShape.stepped(from, by, new Vec3(0, 0, 0), 0.6, List.of(SLOPE));
        assertEquals(0.2, up.x, 1.0E-9);
        assertEquals(0.2, up.y, 1.0E-9);
        assertEquals(0.0, up.z);
        var free = new Vec3(0.2, 0, 0);
        assertSame(free, OwnBoxShape.stepped(from, by, free, 0.6, List.of(SLOPE)));
        var wall = new Vec3(0, 0, 0);
        assertSame(wall, OwnBoxShape.stepped(from, by, wall, 0.6, List.of(SLOPE, Shapes.block().move(10, 65, 10))), "no room above");
    }

    public static class Plain {
        public double calculateXOffset(Plain other, double by) {
            return by;
        }

        public double calculateYOffset(Plain other, double by) {
            return by;
        }
    }

    public static class Named extends Plain {}

    public static class Turned extends Plain {
        @Override
        public double calculateYOffset(Plain other, double by) {
            return 0;
        }
    }

    @Test
    void onlyABoxWithARuleOfItsOwnIsAsked() {
        String[] rules = {"calculateXOffset", "calculateYOffset"};
        assertFalse(OwnBoxShape.hasRules(Plain.class, Plain.class, rules));
        assertFalse(OwnBoxShape.hasRules(Named.class, Plain.class, rules));
        assertTrue(OwnBoxShape.hasRules(Turned.class, Plain.class, rules));
    }

    @Test
    void aBlockWithoutBoxesStaysEmpty() {
        assertSame(Shapes.empty(), OwnBoxShape.of(Shapes.empty(), POS, OwnBoxShapeTest::slope));
    }
}
