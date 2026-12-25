package org.kylebeep.legacyconnector.compat.mods.witchery;

import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.PriorityQueue;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * MOD-SPECIFIC (Witchery 1.7.10, town walls): see the loader's {@code TownWallGround1710}, whose rewritten {@code placeWalls} calls this. The mod
 * begins every column of its wall at the height of the one post in the village's middle and goes down to the ground: ground above the post gets no
 * wall, and going up a slope steeper than one block a step the wall ends below the grass. Its villages stood on flat land; a modern village also
 * stands on hills. Here a column begins above its own ground, and the wall's top is planned for the whole ring before the first block is placed:
 * nowhere lower than the mod's nine blocks, and a step of one block from column to column as far as {@link #EXTRA} allows. On flat ground both
 * are what the mod does by itself.
 */
public final class TownWallHooks {
    /** The mod's own height: the top is nine blocks above the block below the ground's surface. */
    private static final int HEIGHT = 9;
    /** What the top has at least over the highest ground beside the column, on a slope across the wall. */
    private static final int OVER_SIDE = 5;
    /** So much higher than its nine blocks a column may get to keep the steps at one block; at a steeper cliff the top steps by more. */
    static final int EXTRA = 12;
    static final int UNKNOWN = Integer.MIN_VALUE;

    private static WeakReference<byte[][]> planned = new WeakReference<>(null);
    private static int[][] starts, tops;

    private TownWallHooks() {}

    /** The ground of the ring, by the columns of the mod's grid. */
    interface Ground {
        /** The height to look down from (no ground is above it), {@link #UNKNOWN} where the chunk is not there. */
        int from(int i, int j);

        /** What the mod's search for the ground counts: a full block that it would not replace. */
        boolean solid(int i, int j, int y);
    }

    /** The height a column's search for the ground begins at (the mod: the post's, {@code postY}). Asked before the column is built. */
    public static int start(World world, byte[][] grid, int i, int j, int minX, int minZ, int postY) {
        if (planned.get() != grid) {
            // once for a village: 1.7.10 loaded the chunks the wall runs through as it read them, however far they were from a player
            World.mcc$loadingReads(() -> plan(grid, new Ground() {
                @Override
                public int from(int a, int b) {
                    int x = minX + a, z = minZ + b, y = UNKNOWN;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            world.getBlock(x + dx, postY, z + dz); // a height alone does not load the chunk
                            if (!world.blockExists(x + dx, postY, z + dz)) return UNKNOWN;
                            y = Math.max(y, world.getHeightValue(x + dx, z + dz));
                        }
                    }
                    return y;
                }

                @Override
                public boolean solid(int a, int b, int y) {
                    Block block = world.getBlock(minX + a, y, minZ + b);
                    Material m = block.getMaterial();
                    return block.isNormalCube() && !m.isReplaceable() && m != Material.leaves && m != Material.wood && m != Material.plants;
                }
            }));
        }
        return starts[i][j] == UNKNOWN ? postY : starts[i][j];
    }

    /** The top of a column (the mod: {@code top}, from the columns built before it), kept where nothing is known of the ground. */
    public static int top(byte[][] grid, int i, int j, int base, int top) {
        if (planned.get() != grid || tops[i][j] == UNKNOWN) return top;
        return Math.max(base, tops[i][j]);
    }

    static void plan(byte[][] grid, Ground ground) {
        int[][] from = new int[grid.length][], need = new int[grid.length][];
        for (int i = 0; i < grid.length; i++) {
            from[i] = new int[grid[i].length];
            need[i] = new int[grid[i].length];
            for (int j = 0; j < grid[i].length; j++) {
                from[i][j] = need[i][j] = UNKNOWN;
                if (!wall(grid, i, j)) continue;
                int y = ground.from(i, j);
                if (y == UNKNOWN) continue;
                int side = UNKNOWN;
                for (int n; y > 1; y--) {
                    n = 0;
                    for (int a = i - 1; a <= i + 1; a++) {
                        for (int b = j - 1; b <= j + 1; b++) if (ground.solid(a, b, y)) n++;
                    }
                    if (n > 0 && side == UNKNOWN) side = y;
                    if (n == 9) break;
                }
                from[i][j] = y;
                need[i][j] = Math.max(y - 1 + HEIGHT, side == UNKNOWN ? UNKNOWN : side + OVER_SIDE);
            }
        }
        starts = from;
        tops = tops(need);
        planned = new WeakReference<>(grid);
    }

    /** As the mod's loop: the border of the grid gets no wall. */
    private static boolean wall(byte[][] grid, int i, int j) {
        return i > 0 && j > 0 && i < grid.length - 1 && j < grid[i].length - 1 && grid[i][j] >= 2;
    }

    /** The lowest tops that are nowhere below {@code need} and fall by one block a column, but stay within {@link #EXTRA} of it. */
    static int[][] tops(int[][] need) {
        int[][] top = new int[need.length][];
        PriorityQueue<int[]> open = new PriorityQueue<>(Comparator.comparingInt((int[] c) -> -c[2]));
        for (int i = 0; i < need.length; i++) {
            top[i] = need[i].clone();
            for (int j = 0; j < need[i].length; j++) if (need[i][j] != UNKNOWN) open.add(new int[] {i, j, need[i][j]});
        }
        int[][] beside = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (top[c[0]][c[1]] != c[2]) continue;
            for (int[] d : beside) {
                int i = c[0] + d[0], j = c[1] + d[1];
                if (i < 0 || j < 0 || i >= need.length || j >= need[i].length || need[i][j] == UNKNOWN) continue;
                int t = Math.min(c[2] - 1, need[i][j] + EXTRA);
                if (t <= top[i][j]) continue;
                top[i][j] = t;
                open.add(new int[] {i, j, t});
            }
        }
        return top;
    }
}
