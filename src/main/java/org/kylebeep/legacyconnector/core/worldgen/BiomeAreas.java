package org.kylebeep.legacyconnector.core.worldgen;

/**
 * Divides the world into large irregular areas, each with its own random-looking number. The same seed always gives the same map.
 *
 * <p>There is one centre per grid square ({@link #SIZE} wide unless told otherwise), moved around inside it; a place belongs to the nearest centre. Before that the place is
 * shifted by smooth noise, so borders are wavy instead of straight.
 *
 * <p>All coordinates are quart positions (4 blocks), the scale biomes are stored in.
 */
final class BiomeAreas {
    /** Average width of an area: 128 quarts = 512 blocks (TerraBlender's default: seven doublings of one quart). */
    static final int SIZE = 128;

    private final long seed;
    private final int size;

    BiomeAreas(long seed) {
        this(seed, SIZE);
    }

    /** Areas of another average width, with borders as wavy for their size. */
    BiomeAreas(long seed, int size) {
        this.seed = mix(seed);
        this.size = size;
    }

    /** The number of the area a place is in. */
    long at(int x, int z) {
        double scale = size / (double) SIZE;
        int wide = Math.max(1, size * 3 / 8);
        int narrow = Math.max(1, size * 3 / 32);
        double px = x + scale * (24 * noise(1, x, z, wide) + 6 * noise(2, x, z, narrow));
        double pz = z + scale * (24 * noise(3, x, z, wide) + 6 * noise(4, x, z, narrow));
        int squareX = (int) Math.floor(px / size);
        int squareZ = (int) Math.floor(pz / size);
        long nearest = 0;
        double best = Double.MAX_VALUE;
        for (int cx = squareX - 1; cx <= squareX + 1; cx++) {
            for (int cz = squareZ - 1; cz <= squareZ + 1; cz++) {
                long centre = hash(0, cx, cz);
                // the middle half of the square: a centre two squares away is then never the nearest
                double dx = (cx + 0.25 + 0.5 * fraction(centre)) * size - px;
                double dz = (cz + 0.25 + 0.5 * fraction(mix(centre))) * size - pz;
                double distance = dx * dx + dz * dz;
                if (distance < best) {
                    best = distance;
                    nearest = centre;
                }
            }
        }
        return nearest;
    }

    /** Smooth noise from -1 to 1 whose bumps are {@code width} quarts apart. */
    private double noise(int salt, int x, int z, int width) {
        int gx = Math.floorDiv(x, width);
        int gz = Math.floorDiv(z, width);
        double tx = smooth(Math.floorMod(x, width) / (double) width);
        double tz = smooth(Math.floorMod(z, width) / (double) width);
        double near = lerp(tx, fraction(hash(salt, gx, gz)), fraction(hash(salt, gx + 1, gz)));
        double far = lerp(tx, fraction(hash(salt, gx, gz + 1)), fraction(hash(salt, gx + 1, gz + 1)));
        return 2 * lerp(tz, near, far) - 1;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private long hash(int salt, int x, int z) {
        return mix(mix(mix(seed + salt) + x) + z);
    }

    /** A random-looking number from 0 (included) to 1 (excluded). */
    static double fraction(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }

    /** SplitMix64's step: every bit of the input changes about half the bits of the result. */
    static long mix(long v) {
        v += 0x9E3779B97F4A7C15L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }
}
