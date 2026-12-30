package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.LegacySearches.Action;

/** What one command, packet, click or teleport of legacy code may load. */
class LegacyActionsTest {
    private static int greedy() {
        int got = 0;
        while (got < 10_000 && LegacySearches.take()) got++;
        return got;
    }

    @Test
    void eachKindHasItsBoundAndItEndsWithTheAction() {
        for (Action kind : Action.values()) assertEquals(kind.chunks, LegacySearches.<Integer>action(kind, LegacyActionsTest::greedy));
        assertTrue(Action.ARRIVAL.chunks >= 26 * 26, "a portal search of 200 blocks around");
        assertFalse(LegacySearches.inAction());
    }

    @Test
    void aTeleportInsideAPacketHasItsOwnBound() {
        LegacySearches.action(Action.REQUEST, () -> {
            assertTrue(LegacySearches.take());
            assertEquals(Action.ARRIVAL.chunks, LegacySearches.<Integer>action(Action.ARRIVAL, LegacyActionsTest::greedy));
            assertEquals(Action.REQUEST.chunks - 1, greedy());
        });
    }

    @Test
    void aStructureSearchInsideAnActionHasItsOwnChunks() {
        for (Action kind : Action.values()) {
            LegacySearches.action(kind, () -> {
                assertEquals(LegacySearches.MAX_CHUNKS, LegacySearches.<Integer>run(new Object(), "Stronghold", 0, 0, true, LegacyActionsTest::greedy), kind.name());
                assertEquals(kind.chunks, greedy(), "the action's own are untouched: " + kind);
            });
        }
    }

    /** Makes the search or action now running look as if it had begun a minute ago: a slow or busy machine. */
    private static void aMinutePasses(String which) {
        try {
            java.lang.reflect.Field running = LegacySearches.class.getDeclaredField(which);
            running.setAccessible(true);
            Object budget = ((ThreadLocal<?>) running.get(null)).get();
            java.lang.reflect.Field start = budget.getClass().getDeclaredField("start");
            start.setAccessible(true);
            start.setLong(budget, start.getLong(budget) - 60_000_000_000L);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void theClockOfAnActionEndsNoSearchInsideIt() {
        PlayerLoads usedUp = new PlayerLoads("someone", () -> 0L);
        for (int i = 0; i < PlayerLoads.CHUNKS; i++) assertTrue(usedUp.take(Action.CLICK));
        for (Action kind : new Action[] {Action.CLICK, Action.REQUEST}) {
            LegacySearches.<Object>action(kind, usedUp, () -> {
                aMinutePasses("ACTION");
                assertEquals(LegacySearches.MAX_CHUNKS, LegacySearches.<Integer>run(new Object(), "Stronghold", 0, 0, true, () -> {
                    aMinutePasses("RUNNING");
                    return greedy();
                }), kind.name());
                assertFalse(LegacySearches.take(), "what the action reads besides the search is over");
                return null;
            });
        }
    }

    @Test
    void whatRunsWhileAChunkIsAwaitedIsNotPartOfTheAction() {
        LegacySearches.action(Action.CLICK, () -> {
            LegacySearches.suspended(() -> assertFalse(LegacySearches.inAction()));
            assertTrue(LegacySearches.inAction());
        });
        try {
            LegacySearches.action(Action.CLICK, () -> {
                throw new IllegalStateException();
            });
        } catch (IllegalStateException expected) {
            assertFalse(LegacySearches.inAction());
        }
    }

    @Test
    void withoutAPlayerThereIsNoClick() {
        assertFalse(LegacySearches.<Boolean>click(null, LegacySearches::inAction));
    }
}
