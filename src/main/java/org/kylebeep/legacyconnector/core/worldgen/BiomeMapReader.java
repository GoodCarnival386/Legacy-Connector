package org.kylebeep.legacyconnector.core.worldgen;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.IntPredicate;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads what one old version's mods changed on its biome map ({@link BiomeMapEdits}), once. That takes seconds where a mod has layers of its own, and
 * TerraBlender wants the answer on the game's thread while the game loads. So the reading starts when the old mods are loaded, on a thread of its own
 * ({@link #ahead}), and the answer is only waited for. One thread and not several: mods' layers may keep what they work with in static fields.
 */
public final class BiomeMapReader {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Biomes");

    /**
     * The biome map without and with the mods' layers.
     *
     * @param madeOf what the map depends on (the layers' classes, the biomes, their climate lists), compared by {@code equals}: what was read ahead
     *        counts only if it is still the same when the answer is needed
     */
    public record Map(BiomeMapEdits.BiomeMap before, BiomeMapEdits.BiomeMap after, List<?> madeOf) {}

    private record Ahead(List<?> madeOf, FutureTask<List<BiomeMapEdits.Edit>> reading) {}

    private final Supplier<Map> maps;
    private final IntPredicate mods;
    private Ahead ahead;
    private volatile List<BiomeMapEdits.Edit> edits;

    /**
     * @param maps makes the map new, null when no mod has a biome or changes the map
     * @param mods whether a number is a mod's biome
     */
    public BiomeMapReader(Supplier<Map> maps, IntPredicate mods) {
        this.maps = maps;
        this.mods = mods;
    }

    /** Starts reading. Failures are left to {@link #edits}, which reads again. */
    public synchronized void ahead() {
        if (ahead != null || edits != null) return;
        try {
            Map map = maps.get();
            if (map == null) return;
            map.after.read(0, 0, 1, 1); // the layers' classes are set up here, not on the other thread while the mods go on loading
            var reading = new FutureTask<>(() -> BiomeMapEdits.between(map.before, map.after, mods));
            Thread thread = new Thread(reading, "Legacy biome map");
            thread.setDaemon(true);
            thread.setContextClassLoader(Thread.currentThread().getContextClassLoader());
            thread.start();
            ahead = new Ahead(map.madeOf, reading);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("The mods' biome map could not be read ahead: {}", e.toString());
        }
    }

    /** What the mods put on the map; reads it now when it was not read ahead or something has changed since. */
    public List<BiomeMapEdits.Edit> edits() {
        List<BiomeMapEdits.Edit> known = edits;
        if (known != null) return known;
        synchronized (this) {
            if (edits != null) return edits;
            List<BiomeMapEdits.Edit> found = List.of();
            try {
                long start = System.nanoTime();
                Map map = maps.get();
                if (map != null) {
                    List<BiomeMapEdits.Edit> read = ahead != null && ahead.madeOf.equals(map.madeOf) ? answer(ahead.reading) : null;
                    found = read != null ? read : BiomeMapEdits.between(map.before, map.after, mods);
                    LOG.info("Biomes that mods put on the biome map with layers of their own: {} (read {}, waited {} ms)", found, read != null ? "ahead" : "now",
                            (System.nanoTime() - start) / 1_000_000);
                }
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Could not read what mods change on the biome map: {}", e.toString());
            }
            ahead = null;
            return edits = found;
        }
    }

    /** Null when the reading failed. */
    private static List<BiomeMapEdits.Edit> answer(FutureTask<List<BiomeMapEdits.Edit>> reading) {
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    return reading.get();
                } catch (InterruptedException e) {
                    interrupted = true;
                } catch (ExecutionException e) {
                    return null;
                }
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
