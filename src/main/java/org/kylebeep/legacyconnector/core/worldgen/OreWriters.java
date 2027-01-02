package org.kylebeep.legacyconnector.core.worldgen;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which legacy world generators place ores. The deep layer (a second call of the generator, moved down) is there for ores only, and a second call
 * is not free of consequences: the mod draws its random numbers again, notes a dungeon down once more, and what it prepares on a thread of its own
 * or for a later tick is placed after the pass is over, where nothing refuses it (Chocolate Quest Repoured built every dungeon twice, #938). So a
 * generator gets the deep pass only once its own run, at its own heights, has written an ore: a tagged ore into natural stone, or any solid block
 * into natural stone by a run that made no room (opened no air over something solid and set no block with a tile entity). A generator of dungeons,
 * trees or flowers is never called a second time.
 *
 * <p>The deep features of a chunk are made before its own run (underground_ores, top_layer_modification), so a pass asked for while the generator
 * is not known yet is kept back and made right after that run: the chunk in which a generator places its first ore gets its deep ores too.
 * Kept per session, by the generator's class.
 */
public final class OreWriters {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/WorldGen");

    private static final Set<String> WRITERS = ConcurrentHashMap.newKeySet();
    /** Per generator: {runs at its own heights, runs of the deep pass}. */
    private static final Map<String, AtomicLong[]> CALLS = new ConcurrentHashMap<>();

    /** What the running call of a generator that is not known yet has done so far. */
    private static final class Watch {
        boolean tagged, untagged, opened;
    }

    private static final ThreadLocal<Watch> WATCH = new ThreadLocal<>();

    /** Deep passes kept back for one chunk of one generator object, until its own run there is over. */
    private static final class Kept {
        private final long chunk;
        private final WeakReference<Object> level;
        private final List<LegacyGenerators.DeepRunner> passes = new ArrayList<>();
        private final List<Integer> bottoms = new ArrayList<>();

        private Kept(long chunk, Object level) {
            this.chunk = chunk;
            this.level = new WeakReference<>(level);
        }
    }

    private static final ThreadLocal<Map<Object, Kept>> LATER = ThreadLocal.withInitial(IdentityHashMap::new);

    private OreWriters() {}

    /** Whether the generator of this class has placed an ore in this session. */
    public static boolean known(String owner) {
        return WRITERS.contains(owner);
    }

    /** Takes the generator of this class for one that places ores; false when it was already. */
    public static boolean learn(String owner) {
        return WRITERS.add(owner);
    }

    /** How often the generator ran: {at its own heights, as a deep pass}. */
    public static long[] calls(String owner) {
        AtomicLong[] c = CALLS.get(owner);
        return c == null ? new long[2] : new long[] {c[0].get(), c[1].get()};
    }

    /** Runs a generator's own code, counted; a run at its own heights of one that is not known yet is watched for ores. */
    public static void running(String owner, boolean deep, Runnable generate) {
        AtomicLong[] count = CALLS.computeIfAbsent(owner, k -> new AtomicLong[] {new AtomicLong(), new AtomicLong()});
        long n = count[deep ? 1 : 0].incrementAndGet();
        // at 16, 256, 4096, ... runs at its own heights: which generators are called a second time, and how often
        if (!deep && n >= 16 && Long.bitCount(n) == 1 && Long.numberOfTrailingZeros(n) % 4 == 0) {
            LOG.info("Legacy world generator {}: {} runs, {} deep layer runs{}", owner, n, count[1].get(), known(owner) ? "" : " (no ore seen: no deep layer)");
        }
        if (deep || known(owner)) {
            generate.run();
            return;
        }
        Watch outer = WATCH.get(), watch = new Watch();
        WATCH.set(watch);
        try {
            generate.run();
        } finally {
            if (outer == null) WATCH.remove();
            else WATCH.set(outer);
            if ((watch.tagged || watch.untagged && !watch.opened) && learn(owner)) {
                LOG.info("Legacy world generator {} places ores: it runs in the deep layer too (seen in run {})", owner, n);
            }
        }
    }

    /** Whether the running call is watched: a world then has to see every write, also one made through a chunk. */
    public static boolean watching() {
        return WATCH.get() != null;
    }

    /** Whether the running call is watched and this write may still change what is known of it (the block it replaces has to be read for that). */
    public static boolean wants(BlockState written) {
        Watch w = WATCH.get();
        return w != null && !w.tagged && written != null && (!w.opened || written.is(Tags.Blocks.ORES));
    }

    /** A write of the watched run, of {@code written} over {@code before} ({@link #wants}). */
    public static void wrote(BlockState written, BlockState before) {
        note(written.isAir(), written.hasBlockEntity(), before.blocksMotion(), before.is(BlockTags.BASE_STONE_OVERWORLD),
                written.is(BlockTags.BASE_STONE_OVERWORLD), written.is(Tags.Blocks.ORES));
    }

    /** One write of the watched run, by what matters about it. */
    static void note(boolean air, boolean tileEntity, boolean overSolid, boolean overStone, boolean stone, boolean taggedOre) {
        Watch w = WATCH.get();
        if (w == null) return;
        if (air) w.opened |= overSolid;
        else if (tileEntity) w.opened = true;
        else if (overStone && !stone) {
            if (taggedOre) w.tagged = true;
            else w.untagged = true;
        } else if (taggedOre && overSolid && !stone) {
            w.tagged = true; // an ore put in the place of another
        }
    }

    /** Whether a deep pass is made now; else it is kept until the generator's own run in this chunk is over ({@link #afterwards}). */
    public static boolean nowOrLater(String owner, Object generator, Object level, int chunkX, int chunkZ, int bottomY, LegacyGenerators.DeepRunner pass) {
        if (known(owner)) return true;
        long chunk = (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
        Kept kept = LATER.get().get(generator);
        if (kept == null || kept.chunk != chunk || kept.level.get() != level) {
            kept = new Kept(chunk, level);
            LATER.get().put(generator, kept);
        }
        kept.passes.add(pass);
        kept.bottoms.add(bottomY);
        return false;
    }

    /** After a generator's own run in a chunk: makes the deep passes kept back for it, if the run showed that it places ores. */
    public static void afterwards(String owner, Object generator, WorldGenLevel level, int chunkX, int chunkZ) {
        afterwards(owner, generator, (Object) level, level, chunkX, chunkZ);
    }

    static void afterwards(String owner, Object generator, Object key, WorldGenLevel level, int chunkX, int chunkZ) {
        Kept kept = LATER.get().remove(generator);
        if (kept == null || !known(owner) || kept.chunk != ((long) chunkX << 32 | chunkZ & 0xFFFFFFFFL) || kept.level.get() != key) return;
        for (int i = 0; i < kept.passes.size(); i++) kept.passes.get(i).run(level, chunkX, chunkZ, kept.bottoms.get(i));
    }
}
