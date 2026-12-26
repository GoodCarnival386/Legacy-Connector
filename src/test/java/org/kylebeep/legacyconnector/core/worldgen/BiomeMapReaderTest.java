package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** What mods put on the old biome map, read while the game goes on loading. */
class BiomeMapReaderTest {
    private static final int OCEAN = 0, OIL = 50;
    /** The threads that read more than a try. */
    private final Set<Thread> readers = ConcurrentHashMap.newKeySet();

    private static BiomeMapEdits.BiomeMap all(int biome) {
        return (x, z, w, d) -> {
            int[] out = new int[w * d];
            java.util.Arrays.fill(out, biome);
            return out;
        };
    }

    private BiomeMapReader.Map map(int biome, List<?> madeOf) {
        var after = all(biome);
        return new BiomeMapReader.Map(all(OCEAN), (x, z, w, d) -> {
            if (w > 1) readers.add(Thread.currentThread());
            return after.read(x, z, w, d);
        }, madeOf);
    }

    @Test
    void theAnswerIsReadAheadOnAnotherThread() {
        var reader = new BiomeMapReader(() -> map(OIL, List.of("oil layer")), id -> id == OIL);
        reader.ahead();
        reader.ahead();
        var edits = reader.edits();
        assertEquals(BiomeMapEdits.between(all(OCEAN), all(OIL), id -> id == OIL), edits);
        assertEquals(OIL, edits.get(0).biome());
        assertEquals(1, readers.size());
        assertFalse(readers.contains(Thread.currentThread()));
    }

    /** A mod whose postInit waits for the modern mods adds its layer after the reading began. */
    @Test
    void aMapThatChangedSinceIsReadAgain() {
        var made = new AtomicInteger();
        var reader = new BiomeMapReader(() -> made.getAndIncrement() == 0 ? map(OCEAN, List.of("one")) : map(OIL, List.of("one", "two")), id -> id == OIL);
        reader.ahead();
        assertEquals(1, reader.edits().size());
        assertTrue(readers.contains(Thread.currentThread()));
        reader.edits();
        assertEquals(2, made.get(), "read once");
    }

    @Test
    void aReadingThatFailedIsDoneAgain() {
        var main = Thread.currentThread();
        var reader = new BiomeMapReader(() -> new BiomeMapReader.Map(all(OCEAN), (x, z, w, d) -> {
            if (Thread.currentThread() != main) throw new IllegalStateException("a layer that wants the game's thread");
            return all(OIL).read(x, z, w, d);
        }, List.of()), id -> id == OIL);
        reader.ahead();
        assertEquals(1, reader.edits().size());
    }

    @Test
    void nothingIsReadWhenNoModChangesTheMap() {
        var reader = new BiomeMapReader(() -> null, id -> { throw new AssertionError(); });
        reader.ahead();
        assertTrue(reader.edits().isEmpty());
    }

    @Test
    void aMapThatCannotBeMadeIsNoMap() {
        var reader = new BiomeMapReader(() -> { throw new IllegalStateException("a mod's handler"); }, id -> true);
        reader.ahead();
        assertTrue(reader.edits().isEmpty());
    }
}
