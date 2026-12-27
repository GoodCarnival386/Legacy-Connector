package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.Test;

/** Boxes without thickness stop an entity, as {@code AxisAlignedBB.calculateXOffset/YOffset/ZOffset} up to 1.12.2 did. */
class FlatBoxesTest {
    private static final double CLOSE = 1.0E-4;

    /** A player's box with the feet at {@code y}, standing in the middle of the block column 1, 25. */
    private static AABB player(double x, double y) {
        return new AABB(x - 0.3, y, 25.2, x + 0.3, y + 1.8, 25.8);
    }

    @Test
    void aFlatFloorHoldsFromAboveAndStopsAHeadFromBelow() {
        var floor = FlatBoxes.collision(new AABB(1, 148.8889, 25, 2, 148.8889, 26));
        assertEquals(-0.1111, floor.collide(Direction.Axis.Y, player(1.5, 149), -0.5), 1.0E-7, "its top is where the mod put it");
        assertEquals(0, floor.collide(Direction.Axis.Y, player(1.5, 148.8889), -0.08), 1.0E-7);
        assertEquals(0.0889, floor.collide(Direction.Axis.Y, player(1.5, 147), 0.5), CLOSE);
        assertEquals(0.4, floor.collide(Direction.Axis.X, player(0.5, 148.8889), 0.4), "nobody standing on it is held sideways");
        assertEquals(0.2, floor.collide(Direction.Axis.X, player(0.5, 148), 0.4), 1.0E-7, "but one who stands through its height is");
    }

    @Test
    void aFlatWallStopsFromBothSides() {
        var wall = FlatBoxes.collision(1.5, 0, 25, 1.5, 1, 26);
        assertEquals(0.2, wall.collide(Direction.Axis.X, player(1, 0), 0.5), CLOSE);
        assertEquals(-0.2, wall.collide(Direction.Axis.X, player(2, 0), -0.5), CLOSE);
        assertEquals(0.2, FlatBoxes.collision(1, 0, 26, 2, 1, 26).collide(Direction.Axis.Z, player(1.5, 0), 0.5), CLOSE);
    }

    @Test
    void whatEnclosesNothingStaysEmptyAndOrdinaryBoxesAreTheGames() {
        assertTrue(FlatBoxes.collision(0, 0, 0, 0, 0, 0).isEmpty());
        assertTrue(FlatBoxes.collision(0, 0, 0, 1, 0, 0).isEmpty());
        assertTrue(FlatBoxes.collision(0, 1, 0, 1, 0, 1).isEmpty(), "inverted");
        assertEquals(Shapes.create(0, 0, 0, 1, 0.5, 1).bounds(), FlatBoxes.collision(0, 0, 0, 1, 0.5, 1).bounds());
    }

    @Test
    void aFlatFloorStaysInAJoinedShape() {
        var both = Shapes.or(FlatBoxes.collision(0, 0, 0, 1, 0, 1), Shapes.create(0, 0.5, 0, 1, 1, 1));
        assertEquals(2, both.toAabbs().size());
    }
}
