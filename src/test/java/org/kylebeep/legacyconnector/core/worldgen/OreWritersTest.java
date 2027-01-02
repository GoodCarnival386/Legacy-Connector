package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Only a generator that has placed an ore gets the deep pass (#938). Made-up generators; one write is what matters about it. */
class OreWritersTest {
    private static final Object LEVEL = new Object();

    private static void ore() {
        OreWriters.note(false, false, true, true, false, false); // an untagged block into natural stone
    }

    private static void taggedOre() {
        OreWriters.note(false, false, true, true, false, true);
    }

    private static void air() {
        OreWriters.note(true, false, true, true, false, false);
    }

    private static void chest() {
        OreWriters.note(false, true, true, true, false, false);
    }

    /** One chunk as the game makes it: the deep features first, the generator's own run, then what waited for it. */
    private static List<Integer> chunk(String name, Object generator, int x, Runnable own) {
        List<Integer> deep = new ArrayList<>();
        LegacyGenerators.DeepRunner pass = (level, cx, cz, bottom) -> OreWriters.running(name, true, () -> deep.add(bottom));
        for (int bottom : new int[] {-64, -48}) {
            if (OreWriters.nowOrLater(name, generator, LEVEL, x, 0, bottom, pass)) pass.run(null, x, 0, bottom);
        }
        OreWriters.running(name, false, own);
        OreWriters.afterwards(name, generator, LEVEL, null, x, 0);
        return deep;
    }

    @Test
    void anOreGeneratorGetsTheDeepPassFromItsFirstOreOn() {
        Object generator = new Object();
        assertEquals(List.of(), chunk("test.Ores", generator, 0, () -> {}), "no ore in this chunk: nothing known");
        assertEquals(List.of(-64, -48), chunk("test.Ores", generator, 1, OreWritersTest::ore), "made after the run that showed it");
        assertEquals(List.of(-64, -48), chunk("test.Ores", generator, 2, () -> {}), "known: made in their own place");
        assertArrayEquals(new long[] {3, 4}, OreWriters.calls("test.Ores"));
    }

    @Test
    void aGeneratorOfOtherBlocksIsNeverCalledAgain() {
        Object generator = new Object();
        for (int x = 0; x < 20; x++) {
            assertEquals(List.of(), chunk("test.Dungeons", generator, x, () -> {
                ore(); // stone bricks into the rock, before the rooms are opened
                air();
                chest();
                OreWriters.note(false, false, true, false, false, false); // planks over dirt
                OreWriters.note(false, false, false, false, false, false); // a tree in the open
            }));
        }
        assertFalse(OreWriters.known("test.Dungeons"));
        assertArrayEquals(new long[] {20, 0}, OreWriters.calls("test.Dungeons"));
    }

    @Test
    void aGeneratorThatPutsItsWorkOffIsNeverCalledAgain() {
        List<Runnable> later = new ArrayList<>();
        Object generator = new Object();
        assertEquals(List.of(), chunk("test.Deferred", generator, 0, () -> later.add(OreWritersTest::ore)));
        later.forEach(Runnable::run); // on a later tick, outside the run
        assertFalse(OreWriters.known("test.Deferred"));
        assertArrayEquals(new long[] {1, 0}, OreWriters.calls("test.Deferred"));
    }

    @Test
    void aTaggedOreCountsBesideARoom() {
        chunk("test.Both", new Object(), 0, () -> {
            air();
            taggedOre();
        });
        assertTrue(OreWriters.known("test.Both"));
    }
}
