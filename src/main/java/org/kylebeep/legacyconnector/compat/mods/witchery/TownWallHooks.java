package org.kylebeep.legacyconnector.compat.mods.witchery;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.PriorityQueue;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * MOD-SPECIFIC (Witchery 1.7.10, town walls): see the loader's {@code TownWallGround1710}, whose rewritten {@code placeWalls} calls this. The mod
 * begins every column of its wall at the height of the one post in the village's middle and goes down to the ground: ground above the post gets no
 * wall, and going up a slope steeper than one block a step the wall ends below the grass. Its villages stood on flat land; a modern village also
 * stands on hills. Here a column begins above its own ground, and the wall's top is planned for the whole ring before the first block is placed:
 * nowhere lower than the mod's nine blocks, and a step of one block from column to column, so beside a cliff the wall is as high as the way down
 * needs, as the mod's own is where it goes down. On flat ground both are what the mod does by itself. The mouth of a cave is crossed like water, on
 * the height of its rims: 1.7.10's land had no openings as wide as a village's wall, and the wall went down to the cave's floor.
 */
public final class TownWallHooks {
    /** The mod's own height: the top is nine blocks above the block below the ground's surface. */
    private static final int HEIGHT = 9;
    /** What the top has at least over the highest ground beside the column, on a slope across the wall. */
    private static final int OVER_SIDE = 5;
    /** Ground so far below the land's height without caves is a cave's: the tolerance of the game's own surface rules. */
    private static final int CAVE = 8;
    static final int UNKNOWN = Integer.MIN_VALUE;

    private static WeakReference<byte[][]> planned = new WeakReference<>(null);
    private static int[][] starts, tops, floors;

    private TownWallHooks() {}

    /** The ground of the ring, by the columns of the mod's grid. */
    interface Ground {
        /** The height to look down from (no ground is above it), {@link #UNKNOWN} where the chunk is not there. */
        int from(int i, int j);

        /** What the mod's search for the ground counts: a full block that it would not replace. */
        boolean solid(int i, int j, int y);

        /** The height of the land here as if it had no caves, {@link #UNKNOWN} where the world cannot say. */
        default int land(int i, int j) {
            return UNKNOWN;
        }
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

                @Override
                public int land(int a, int b) {
                    return TownWallHooks.land(world, minX + a, minZ + b);
                }
            }));
        }
        return starts[i][j] == UNKNOWN ? postY : starts[i][j];
    }

    /** The height a column's search for the ground ends at although it found none (the mod: 1), over a cave the height of the rims. */
    public static int floor(byte[][] grid, int i, int j) {
        return planned.get() != grid || floors[i][j] == UNKNOWN ? 1 : floors[i][j];
    }

    /** What the game's surface rules take for the surface: the noise of the land before caves are cut into it (NoiseChunk.preliminarySurfaceLevel). */
    static int land(World world, int x, int z) {
        if (!(world.mcc$level() instanceof ServerLevel level) || !(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) return UNKNOWN;
        var noise = generator.generatorSettings().value().noiseSettings();
        var density = level.getChunkSource().randomState().router().initialDensityWithoutJaggedness();
        for (int y = noise.minY() + noise.height(); y >= noise.minY(); y -= noise.getCellHeight()) {
            if (density.compute(new DensityFunction.SinglePointContext(x & ~3, y, z & ~3)) > 0.390625D) return y;
        }
        return UNKNOWN;
    }

    /** The top of a column (the mod: {@code top}, from the columns built before it), kept where nothing is known of the ground. */
    public static int top(byte[][] grid, int i, int j, int base, int top) {
        if (planned.get() != grid || tops[i][j] == UNKNOWN) return top;
        return Math.max(base, tops[i][j]);
    }

    static void plan(byte[][] grid, Ground ground) {
        int[][] from = new int[grid.length][], need = new int[grid.length][], floor = new int[grid.length][];
        boolean[][] cave = new boolean[grid.length][];
        for (int i = 0; i < grid.length; i++) {
            from[i] = new int[grid[i].length];
            need[i] = new int[grid[i].length];
            floor[i] = new int[grid[i].length];
            cave[i] = new boolean[grid[i].length];
            for (int j = 0; j < grid[i].length; j++) {
                from[i][j] = need[i][j] = floor[i][j] = UNKNOWN;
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
                int land = ground.land(i, j);
                cave[i][j] = land != UNKNOWN && y < land - CAVE;
                need[i][j] = Math.max(y - 1 + HEIGHT, side == UNKNOWN ? UNKNOWN : side + OVER_SIDE);
            }
        }
        double[][] over = overCaves(from, cave);
        for (int i = 0; i < grid.length; i++) {
            for (int j = 0; j < grid[i].length; j++) {
                if (!cave[i][j] || Double.isNaN(over[i][j])) continue;
                int y = (int) Math.round(over[i][j]);
                if (y <= from[i][j]) continue;
                from[i][j] = y;
                floor[i][j] = y - 1;
                need[i][j] = y - 1 + HEIGHT;
            }
        }
        floors = floor;
        starts = from;
        tops = tops(need);
        planned = new WeakReference<>(grid);
    }

    /**
     * The height at which each column over a cave crosses it: an even way from rim to rim along the wall, which is what the mean of a column's
     * neighbours comes to. Not a number for a cave the wall never leaves; that one keeps its floor.
     */
    private static double[][] overCaves(int[][] ground, boolean[][] cave) {
        double[][] over = new double[ground.length][];
        ArrayDeque<int[]> next = new ArrayDeque<>();
        for (int i = 0; i < ground.length; i++) {
            over[i] = new double[ground[i].length];
            for (int j = 0; j < ground[i].length; j++) {
                over[i][j] = cave[i][j] || ground[i][j] == UNKNOWN ? Double.NaN : ground[i][j];
                if (!Double.isNaN(over[i][j])) next.add(new int[] {i, j});
            }
        }
        // the nearest rim's height first, so that the evening out has little to do
        ArrayList<int[]> cells = new ArrayList<>();
        while (!next.isEmpty()) {
            int[] c = next.poll();
            for (int[] d : BESIDE) {
                int i = c[0] + d[0], j = c[1] + d[1];
                if (i < 0 || j < 0 || i >= ground.length || j >= ground[i].length || !cave[i][j] || !Double.isNaN(over[i][j])) continue;
                over[i][j] = over[c[0]][c[1]];
                cells.add(new int[] {i, j});
                next.add(new int[] {i, j});
            }
        }
        double moved = 1;
        for (int round = 0; round < 20000 && moved > 0.0005D; round++) {
            moved = 0;
            for (int k = 0; k < cells.size(); k++) {
                int[] c = cells.get(round % 2 == 0 ? k : cells.size() - 1 - k);
                double sum = 0;
                int n = 0;
                for (int[] d : BESIDE) {
                    int i = c[0] + d[0], j = c[1] + d[1];
                    if (i < 0 || j < 0 || i >= ground.length || j >= ground[i].length || Double.isNaN(over[i][j])) continue;
                    sum += over[i][j];
                    n++;
                }
                moved = Math.max(moved, Math.abs(sum / n - over[c[0]][c[1]]));
                over[c[0]][c[1]] = sum / n;
            }
        }
        return over;
    }

    private static final int[][] BESIDE = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** As the mod's loop: the border of the grid gets no wall. */
    private static boolean wall(byte[][] grid, int i, int j) {
        return i > 0 && j > 0 && i < grid.length - 1 && j < grid[i].length - 1 && grid[i][j] >= 2;
    }

    /** The lowest tops that are nowhere below {@code need} and fall by one block a column. */
    static int[][] tops(int[][] need) {
        int[][] top = new int[need.length][];
        PriorityQueue<int[]> open = new PriorityQueue<>(Comparator.comparingInt((int[] c) -> -c[2]));
        for (int i = 0; i < need.length; i++) {
            top[i] = need[i].clone();
            for (int j = 0; j < need[i].length; j++) if (need[i][j] != UNKNOWN) open.add(new int[] {i, j, need[i][j]});
        }
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (top[c[0]][c[1]] != c[2]) continue;
            for (int[] d : BESIDE) {
                int i = c[0] + d[0], j = c[1] + d[1];
                if (i < 0 || j < 0 || i >= need.length || j >= need[i].length || need[i][j] == UNKNOWN) continue;
                int t = c[2] - 1;
                if (t <= top[i][j]) continue;
                top[i][j] = t;
                open.add(new int[] {i, j, t});
            }
        }
        return top;
    }
}
