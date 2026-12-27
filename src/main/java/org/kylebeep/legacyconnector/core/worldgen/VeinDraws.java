package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Random;

/**
 * The random numbers of one vein of the game's own vein generator (1.7.10: an angle, two heights, one size per step; they do not depend on what stands there),
 * drawn at once. The generator's random is left as if the vein had been made; the vein's places can be asked for later ({@link #again}).
 */
public final class VeinDraws {
    /** Called for each place of a vein. */
    @FunctionalInterface
    public interface Cells {
        void at(int x, int y, int z);
    }

    private final float angle;
    private final int first, second;
    private final double[] sizes;

    public VeinDraws(Random rand, int count) {
        angle = rand.nextFloat();
        first = rand.nextInt(3);
        second = rand.nextInt(3);
        sizes = new double[Math.max(0, count + 1)];
        for (int i = 0; i < sizes.length; i++) sizes[i] = rand.nextDouble();
    }

    /** A random that gives the same numbers again, for the generator's own code. */
    public Random again() {
        return new Again(this);
    }

    private static final class Again extends Random {
        private static final long serialVersionUID = 1L;
        private final transient VeinDraws of;
        private int heights, steps;

        Again(VeinDraws of) {
            super(0L);
            this.of = of;
        }

        @Override
        public float nextFloat() {
            return of.angle;
        }

        @Override
        public int nextInt(int bound) {
            return heights++ == 0 ? of.first : of.second;
        }

        @Override
        public double nextDouble() {
            return of.sizes[steps++];
        }
    }

    /** How far from the start's middle (8, 0, 8) a vein of this size reaches to each side; half as much again is room for rounding. */
    public static int reach(int count) {
        return (int) Math.ceil(count * 3 / 16.0) + 2;
    }
}
