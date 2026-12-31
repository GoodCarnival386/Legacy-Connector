package legacyconnector.v1_7_10.net.minecraft.world.gen.layer;

/** 1.7.10 shared int[] pool. Here every request is a fresh array, which is thread-safe for parallel world gen. */
public class IntCache {
    public static int[] getIntCache(int size) {
        // The original pool hands out 256 cells for every request up to 256, and above that arrays as long as the largest request so far (the
        // parent layers ask for a wider window first), so layers that read or write a little past their request (an off-by-one border) never
        // fail there. Fresh arrays keep the first length and have a fixed spare part above it: how long one is never depends on earlier requests.
        return new int[size <= 256 ? 256 : size + Math.max(256, size >> 3)];
    }

    public static void resetIntCache() {
    }

    public static String getCacheSizes() {
        return "cache: 0, tcache: 0, allocated: 0, tallocated: 0";
    }
}
