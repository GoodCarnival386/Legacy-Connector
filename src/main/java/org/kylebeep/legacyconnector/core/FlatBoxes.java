package org.kylebeep.legacyconnector.core;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Collision boxes of old mods as shapes. Up to 1.12.2 an entity was stopped by comparing the edges of two boxes ({@code AxisAlignedBB.calculateYOffset}), so a
 * box without thickness held as any other: a floor laid on water, a cloud. {@link Shapes#create(AABB)} answers the empty shape for a box thinner than 1e-7.
 */
public final class FlatBoxes {
    /** Thick enough for the 1e-7 the modern collision allows itself, too thin to be noticed. */
    private static final double THIN = 1.0E-5;
    private static final double NOTHING = 1.0E-7;

    private FlatBoxes() {}

    /**
     * The box as a shape to collide with. One that is flat in one axis gets a hair of thickness: a floor below its top, which stays where it is, a wall to
     * both sides. One without extent in two axes or more stays empty, as mods say "nothing" with it.
     */
    public static VoxelShape collision(double x1, double y1, double z1, double x2, double y2, double z2) {
        double[] b = thick(x1, y1, z1, x2, y2, z2);
        return Shapes.create(b[0], b[1], b[2], b[3], b[4], b[5]);
    }

    /** The box's edges (the lower three, then the upper three) with that hair of thickness, for {@link BoxShapes}. */
    static double[] thick(double x1, double y1, double z1, double x2, double y2, double z2) {
        boolean x = flat(x1, x2), y = flat(y1, y2), z = flat(z1, z2);
        if (x ? !y && !z : y != z) {
            if (y) {
                y1 = y2 - THIN;
            } else if (x) {
                x1 -= THIN / 2;
                x2 += THIN / 2;
            } else {
                z1 -= THIN / 2;
                z2 += THIN / 2;
            }
        }
        return new double[] {x1, y1, z1, x2, y2, z2};
    }

    public static VoxelShape collision(AABB box) {
        return collision(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private static boolean flat(double from, double to) {
        return to >= from && to - from < NOTHING;
    }
}
