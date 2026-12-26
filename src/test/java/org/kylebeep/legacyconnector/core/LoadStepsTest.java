package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** All legacy mods load inside one registry event: what one of them breaks there must not cost the others anything. */
class LoadStepsTest {
    private final LegacyModRecord broken = mod("1.7.10", "lsbroken"), whole = mod("1.7.10", "lswhole"), later = mod("1.12.2", "lslater");
    private List<LegacyModRecord> mods;

    private static LegacyModRecord mod(String version, String id) {
        var meta = new JsonObject();
        meta.addProperty("modernId", id);
        return new LegacyModRecord(version, id, "example.Main", null, null, meta);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void add() throws Exception {
        var field = LegacyMods.class.getDeclaredField("MODS");
        field.setAccessible(true);
        mods = (List<LegacyModRecord>) field.get(null);
        mods.addAll(List.of(broken, whole, later));
        LegacyLifecycle.forgetIncomplete();
    }

    @AfterEach
    void remove() {
        mods.removeAll(List.of(broken, whole, later));
        LegacyLifecycle.forgetIncomplete();
    }

    @Test
    void oneModsThingIsLeftOut() {
        for (Throwable thrown : new Throwable[] {new IllegalStateException("test"), new AssertionError("test"), new NoSuchFieldError("test"), new StackOverflowError()}) {
            LegacyLifecycle.forgetIncomplete();
            var done = new ArrayList<LegacyModRecord>();
            LoadSteps.each(List.of(broken, whole, later), "the content of", m -> m, m -> {
                if (m == broken) LoadStepsTest.<RuntimeException>sneak(thrown);
                done.add(m);
            });
            assertEquals(List.of(whole, later), done);
            assertTrue(LegacyLifecycle.isIncomplete(broken));
            assertFalse(LegacyLifecycle.isIncomplete(whole));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneak(Throwable t) throws T {
        throw (T) t;
    }

    @Test
    void aThingThatCannotBeNamedIsLeftOutToo() {
        Object nameless = new Object() {
            @Override
            public String toString() {
                throw new IllegalStateException("no name");
            }
        };
        LoadSteps.each(List.of(nameless), "the thing", t -> {
            throw new IllegalStateException("no owner");
        }, t -> {
            throw new IllegalStateException("test");
        });
    }

    /** The loop runs over a copy: a mod's code may register more while it is asked. */
    @Test
    void thingsMayBeAddedMeanwhile() {
        var things = new ArrayList<>(List.of("a", "b"));
        LoadSteps.each(things, "the thing", t -> null, t -> things.add(t + t));
        assertEquals(List.of("a", "b", "aa", "bb"), things);
    }

    @Test
    void aStepThatStopsIsSaidAndTheNextRuns() {
        assertFalse(LoadSteps.step("1.7.10", "the test", () -> {
            throw new java.io.IOException("test");
        }));
        assertTrue(LegacyLifecycle.isIncomplete(whole), "nobody knows whose names are missing");
        assertFalse(LegacyLifecycle.isIncomplete(later));
        assertTrue(LoadSteps.step("1.7.10", "the test", () -> {}));
    }

    @Test
    void theGameStillStopsWhenItCannotGoOn() {
        assertThrows(OutOfMemoryError.class, () -> LoadSteps.step(null, "the test", () -> {
            throw new OutOfMemoryError("test");
        }));
    }
}
