package org.kylebeep.legacyconnector.v1_13_2.world;

/** 1.13's {@code AreaDimension}: the window of cells a biome layer was asked for (start and size). 1.14 dropped it. Members keep their 1.13 ids. */
public final class AreaDimension1132 {
    private final int startX, startZ, xSize, zSize;

    public AreaDimension1132(int startX, int startZ, int xSize, int zSize) {
        this.startX = startX;
        this.startZ = startZ;
        this.xSize = xSize;
        this.zSize = zSize;
    }

    /** The window of the one cell at (x, z). */
    public static AreaDimension1132 cell(int x, int z) {
        return new AreaDimension1132(x, z, 1, 1);
    }

    /** {@code getStartX()}. */
    public int func_202690_a() {
        return startX;
    }

    /** {@code getStartZ()}. */
    public int func_202691_b() {
        return startZ;
    }

    /** {@code getXSize()}. */
    public int func_202688_c() {
        return xSize;
    }

    /** {@code getZSize()}. */
    public int func_202689_d() {
        return zSize;
    }
}
