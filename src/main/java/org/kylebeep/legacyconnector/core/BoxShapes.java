package org.kylebeep.legacyconnector.core;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One shape made of the list of collision boxes an old block gives. The old game kept the list and tried its boxes one after the other, so a block could
 * have hundreds (a decoration whose boxes are the cubes of its model). Joining them one by one cuts the whole shape anew for every box, and with boxes that
 * lie on no common grid one block took minutes, each time something moved beside it. Here many boxes are marked in one grid at once, and the shape is kept
 * for the next question.
 */
public final class BoxShapes {
    /** Up to this many boxes are joined by the game's own means. */
    static final int FEW = 8;
    /** The most cells a grid of the boxes' own edges may have; beyond it the edges move to the nearest 1/32, then 1/16 of a block. */
    static final int CELLS = 32 * 32 * 32;
    private static final int KEPT = 1024;
    private static final double SMALLEST = 1.0E-7;
    private static final Map<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private record Key(double[] boxes) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Arrays.equals(boxes, k.boxes);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(boxes);
        }
    }

    private final DoubleArrayList boxes = new DoubleArrayList();

    /**
     * Adds a box, given relative to the block. One that is flat in one axis holds as in the old game ({@link FlatBoxes}); one without an extent in two
     * axes or more is no obstacle and is left out.
     */
    public BoxShapes add(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (!solid(minX, minY, minZ, maxX, maxY, maxZ)) {
            double[] held = FlatBoxes.held(minX, minY, minZ, maxX, maxY, maxZ);
            return held != null && solid(held[0], held[1], held[2], held[3], held[4], held[5]) ? add(held[0], held[1], held[2], held[3], held[4], held[5]) : this;
        }
        boxes.add(even(minX));
        boxes.add(even(minY));
        boxes.add(even(minZ));
        boxes.add(even(maxX));
        boxes.add(even(maxY));
        boxes.add(even(maxZ));
        return this;
    }

    private static boolean solid(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return maxX - minX >= SMALLEST && maxY - minY >= SMALLEST && maxZ - minZ >= SMALLEST;
    }

    /** Adds a box given in the world, for the block at this place. */
    public BoxShapes add(AABB box, net.minecraft.core.BlockPos pos) {
        return add(box.minX - pos.getX(), box.minY - pos.getY(), box.minZ - pos.getZ(), box.maxX - pos.getX(), box.maxY - pos.getY(), box.maxZ - pos.getZ());
    }

    /** Without the last digits a far place leaves: the same block has the same boxes everywhere. */
    private static double even(double v) {
        return Math.rint(v * 1.0E7) / 1.0E7 + 0.0;
    }

    public VoxelShape shape() {
        if (boxes.size() <= FEW * 6) {
            VoxelShape shape = Shapes.empty();
            for (int i = 0; i < boxes.size(); i += 6) {
                shape = Shapes.or(shape, Shapes.create(boxes.getDouble(i), boxes.getDouble(i + 1), boxes.getDouble(i + 2),
                        boxes.getDouble(i + 3), boxes.getDouble(i + 4), boxes.getDouble(i + 5)));
            }
            return shape;
        }
        Key key = new Key(boxes.toDoubleArray());
        VoxelShape known = SHAPES.get(key);
        if (known != null) return known;
        VoxelShape made = marked(key.boxes);
        if (SHAPES.size() >= KEPT) SHAPES.clear();
        SHAPES.put(key, made);
        return made;
    }

    private static VoxelShape marked(double[] exact) {
        double[] b = exact;
        double[][] edges = edges(b);
        for (int grid = 32; grid >= 16 && cells(edges) > CELLS; grid /= 2) edges = edges(b = onGrid(exact, grid));
        BitSetDiscreteVoxelShape cells = new BitSetDiscreteVoxelShape(edges[0].length - 1, edges[1].length - 1, edges[2].length - 1);
        for (int i = 0; i < b.length; i += 6) {
            int toX = at(edges[0], b[i + 3]), toY = at(edges[1], b[i + 4]), toZ = at(edges[2], b[i + 5]);
            for (int x = at(edges[0], b[i]); x < toX; x++) {
                for (int y = at(edges[1], b[i + 1]); y < toY; y++) {
                    for (int z = at(edges[2], b[i + 2]); z < toZ; z++) cells.fill(x, y, z);
                }
            }
        }
        return new ArrayVoxelShape(cells, edges[0], edges[1], edges[2]);
    }

    private static long cells(double[][] edges) {
        return (long) (edges[0].length - 1) * (edges[1].length - 1) * (edges[2].length - 1);
    }

    private static int at(double[] edges, double v) {
        return Arrays.binarySearch(edges, v);
    }

    /** The boxes' edges on each axis, in order, each once. */
    private static double[][] edges(double[] b) {
        double[][] out = new double[3][];
        for (int axis = 0; axis < 3; axis++) {
            double[] all = new double[b.length / 3];
            for (int i = 0, n = 0; i < b.length; i += 6) {
                all[n++] = b[i + axis];
                all[n++] = b[i + axis + 3];
            }
            out[axis] = Arrays.stream(all).sorted().distinct().toArray();
        }
        return out;
    }

    /** The boxes with every edge at the nearest line of a grid; a thinner box stays one cell thick. */
    private static double[] onGrid(double[] b, int grid) {
        double[] out = new double[b.length];
        for (int i = 0; i < b.length; i += 6) {
            for (int axis = 0; axis < 3; axis++) {
                double min = Math.rint(b[i + axis] * grid) + 0.0, max = Math.rint(b[i + axis + 3] * grid) + 0.0;
                if (max <= min) max = min + 1.0;
                out[i + axis] = min / grid;
                out[i + axis + 3] = max / grid;
            }
        }
        return out;
    }
}
