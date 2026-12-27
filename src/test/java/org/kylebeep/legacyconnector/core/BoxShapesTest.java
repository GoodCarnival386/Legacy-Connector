package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

/** {@link BoxShapes}: many boxes become the shape the game's joining gives, at once and once. */
class BoxShapesTest {
    private static AABB[] boxes(int count, long seed) {
        Random random = new Random(seed);
        AABB[] out = new AABB[count];
        for (int i = 0; i < count; i++) {
            double x = random.nextDouble() * 0.9, y = random.nextDouble() * 0.9, z = random.nextDouble() * 0.9;
            out[i] = new AABB(x, y, z, x + 0.05 + random.nextDouble() * 0.05, y + 0.05 + random.nextDouble() * 0.05, z + 0.05 + random.nextDouble() * 0.05);
        }
        return out;
    }

    private static VoxelShape shape(AABB[] boxes, BlockPos pos) {
        BoxShapes out = new BoxShapes();
        for (AABB b : boxes) out.add(b.move(pos), pos);
        return out.shape();
    }

    @Test
    void severalBoxesCoverWhatJoiningThemCovers() {
        AABB[] boxes = boxes(BoxShapes.FEW + 4, 7);
        VoxelShape joined = Shapes.empty();
        for (AABB b : boxes) joined = Shapes.or(joined, Shapes.create(b));
        VoxelShape made = shape(boxes, BlockPos.ZERO);
        for (AABB b : boxes) {
            for (double d : new double[] {-0.001, 0.001}) {
                double x = b.minX + d, y = (b.minY + b.maxY) / 2, z = (b.minZ + b.maxZ) / 2;
                assertEquals(holds(joined, x, y, z), holds(made, x, y, z));
                x = b.maxX + d;
                assertEquals(holds(joined, x, y, z), holds(made, x, y, z));
            }
        }
        assertEquals(joined.bounds().minY, made.bounds().minY, 1.0E-6);
        assertEquals(joined.bounds().maxY, made.bounds().maxY, 1.0E-6);
    }

    private static boolean holds(VoxelShape shape, double x, double y, double z) {
        return Shapes.joinIsNotEmpty(shape, Shapes.create(x - 1.0E-5, y - 1.0E-5, z - 1.0E-5, x + 1.0E-5, y + 1.0E-5, z + 1.0E-5), BooleanOp.AND);
    }

    @Test
    void hundredsOfBoxesOffAnyGridTakeNoTime() {
        AABB[] boxes = boxes(600, 11);
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            VoxelShape made = shape(boxes, new BlockPos(3, 60, -8));
            for (AABB b : boxes) assertTrue(holds(made, (b.minX + b.maxX) / 2, (b.minY + b.maxY) / 2, (b.minZ + b.maxZ) / 2));
            assertFalse(holds(made, 1.5, 0.5, 0.5));
            assertSame(made, shape(boxes, new BlockPos(29999, 200, -70001)), "kept, also for the same block at another place");
        });
    }

    /** Up to 1.12.2 a box without thickness stopped an entity as any other ({@code AxisAlignedBB.calculateYOffset}), among few boxes and among many. */
    @Test
    void aFloorWithoutThicknessHolds() {
        BlockPos far = new BlockPos(29999, 63, -70001);
        AABB feet = new AABB(29999.2, 65, -70000.8, 29999.8, 66.8, -70000.2);
        for (AABB[] others : new AABB[][] {{}, boxes(BoxShapes.FEW + 4, 3)}) {
            BoxShapes boxes = new BoxShapes().add(new AABB(29999, 64, -70001, 30000, 64, -70000), far);
            for (AABB b : others) boxes.add(b.move(far), far);
            double down = boxes.shape().move(far.getX(), far.getY(), far.getZ()).collide(net.minecraft.core.Direction.Axis.Y, feet, -3);
            assertEquals(-1, down, 1.0E-6, others.length + " other boxes");
        }
    }

    @Test
    void fewBoxesStayTheGamesOwnShape() {
        assertTrue(new BoxShapes().shape().isEmpty());
        assertTrue(new BoxShapes().add(0, 0, 0, 1, 0, 0).shape().isEmpty(), "no extent");
        VoxelShape slab = new BoxShapes().add(0, 0, 0, 1, 0.5, 1).shape();
        assertFalse(Shapes.joinIsNotEmpty(slab, Shapes.box(0, 0, 0, 1, 0.5, 1), BooleanOp.NOT_SAME));
    }
}
