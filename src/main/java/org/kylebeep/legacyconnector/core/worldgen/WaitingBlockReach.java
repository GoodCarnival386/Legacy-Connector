package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Block;

/**
 * How far a block looks around itself while it is placed. A block a legacy generator set past its own land is placed on the server thread once its chunk is
 * loaded, and the block's own code runs there: it may look for its controller sixteen blocks away, or soak up the water around it. In 1.7.10 a look into land that was not
 * there loaded it, whatever that took; here the server thread would stand still until the workers have made that chunk. The first time that happens the
 * distance is noted for the block, and the next ones of its kind are placed when the land in that distance is there, so their code sees the same land
 * without a wait.
 */
public final class WaitingBlockReach {
    /** What every block gets: a hopper reads the signal of its neighbours' neighbours. */
    public static final int LEAST = 2;
    /** A block looks this far at most: from here on more chunks would have to be there than a player's surroundings always have. */
    static final int MOST = 32;
    private static final int STEP = 16;

    private static final Map<Block, Integer> REACH = new ConcurrentHashMap<>();
    /** The block being placed; used by the server thread only, inside {@link #placing}. */
    private static final ThreadLocal<Placing> NOW = new ThreadLocal<>();
    /** Whether any thread is placing: without one a request for a chunk skips the thread-local lookup. */
    private static volatile boolean any;

    private record Placing(Block block, int x, int z) {}

    private WaitingBlockReach() {}

    /** The distance in blocks the land has to be there in before {@code block} is placed. */
    public static int of(Block block) {
        return REACH.isEmpty() ? LEAST : REACH.getOrDefault(block, LEAST);
    }

    /** Runs {@code place}, which places {@code block} or tells it something, and notes the missing chunks its code asks for. */
    public static void placing(Block block, int x, int z, Runnable place) {
        Placing before = NOW.get();
        NOW.set(new Placing(block, x, z));
        any = true;
        try {
            place.run();
        } finally {
            if (before == null) {
                NOW.remove();
                any = false;
            } else {
                NOW.set(before);
            }
        }
    }

    /** Whether a block is being placed on this thread. */
    public static boolean active() {
        return any && NOW.get() != null;
    }

    /** The server thread is about to wait for this chunk. */
    public static void missing(int chunkX, int chunkZ) {
        Placing now = NOW.get();
        if (now == null) return;
        int far = Math.max(distance(now.x, chunkX), distance(now.z, chunkZ));
        REACH.merge(now.block, Math.min(MOST, (far + STEP - 1) / STEP * STEP), Math::max);
    }

    /** Blocks from {@code at} to the nearest column of the chunk along one axis; 0 inside it. */
    private static int distance(int at, int chunk) {
        int first = chunk << 4;
        return at < first ? first - at : Math.max(0, at - (first + 15));
    }

    static void forget() {
        REACH.clear();
    }
}
