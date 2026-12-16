package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;

/**
 * A translated mod's reload listener that throws, in its preparation or its application, leaves the reload intact: the other listeners prepare and apply,
 * the reload completes, and the failure is recorded on the mod. A native mod's listener that throws still fails the reload.
 */
class ContainedReloadListener1201Test {
    private static final String MOD = "reloadtestmod";
    private Function<Class<?>, String> saved;

    /** A barrier like Minecraft's: completes when every listener has passed it. */
    private static final class Barrier implements PreparableReloadListener.PreparationBarrier {
        private final CompletableFuture<Void> all = new CompletableFuture<>();
        private int waiting;

        Barrier(int listeners) {
            waiting = listeners;
        }

        @Override
        public synchronized <T> CompletableFuture<T> wait(T value) {
            if (--waiting == 0) all.complete(null);
            return all.thenApply(x -> value);
        }
    }

    abstract static class ModListener implements PreparableReloadListener {
        final List<String> log;

        ModListener(List<String> log) {
            this.log = log;
        }
    }

    /** Throws in the preparation, before reaching the barrier. */
    static final class FailsPreparing extends ModListener {
        FailsPreparing(List<String> log) {
            super(log);
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller p, ProfilerFiller a, Executor bg, Executor game) {
            return CompletableFuture.supplyAsync(() -> {
                throw new IllegalArgumentException("Trailing slash in path flywheel/shaders/");
            }, bg).thenCompose(barrier::wait).thenAccept(x -> log.add("never"));
        }
    }

    /** Throws in the application, after the barrier (a ResourceManagerReloadListener's onResourceManagerReload). */
    static final class FailsApplying extends ModListener {
        FailsApplying(List<String> log) {
            super(log);
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller p, ProfilerFiller a, Executor bg, Executor game) {
            return barrier.wait(null).thenRunAsync(() -> {
                throw new NoSuchMethodError("old member");
            }, game);
        }
    }

    /** Works: prepares, passes the barrier, applies. */
    static final class Works extends ModListener {
        Works(List<String> log) {
            super(log);
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller p, ProfilerFiller a, Executor bg, Executor game) {
            return CompletableFuture.runAsync(() -> log.add("prepared"), bg).thenCompose(barrier::wait).thenRunAsync(() -> log.add("applied"), game);
        }
    }

    @BeforeEach
    void ownedByATranslatedMod() {
        saved = ContainedReloadListener1201.owner;
        ContainedReloadListener1201.owner = c -> c.getName().contains("Native") ? null : MOD;
        LegacyProblems.reset();
    }

    @AfterEach
    void restore() {
        ContainedReloadListener1201.owner = saved;
        LegacyProblems.reset();
    }

    private static CompletableFuture<List<Void>> reload(List<PreparableReloadListener> listeners) {
        Barrier barrier = new Barrier(listeners.size());
        Executor direct = Runnable::run;
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (PreparableReloadListener l : listeners) {
            futures.add(ContainedReloadListener1201.reload(l, barrier, b -> l.reload(b, null, null, null, direct, direct)));
        }
        return net.minecraft.Util.sequenceFailFast(futures);
    }

    @Test
    void aListenerThatFailsPreparingLeavesTheReloadIntact() throws Exception {
        List<String> log = new ArrayList<>();
        CompletableFuture<List<Void>> done = reload(List.of(new FailsPreparing(log), new Works(log)));
        done.get(5, TimeUnit.SECONDS);
        assertEquals(List.of("prepared", "applied"), log, "the other listener prepared and applied; the failed one did not hold the barrier");
        assertEquals(1, LegacyProblems.count(MOD, LegacyProblems.Kind.RUNTIME_ERROR));
    }

    @Test
    void aListenerThatFailsApplyingLeavesTheReloadIntact() throws Exception {
        List<String> log = new ArrayList<>();
        reload(List.of(new Works(log), new FailsApplying(log))).get(5, TimeUnit.SECONDS);
        assertEquals(List.of("prepared", "applied"), log);
        assertEquals(1, LegacyProblems.count(MOD, LegacyProblems.Kind.RUNTIME_ERROR));
    }

    @Test
    void aListenerThatThrowsWhenStartedLeavesTheReloadIntact() throws Exception {
        List<String> log = new ArrayList<>();
        PreparableReloadListener throwsAtOnce = new ModListener(log) {
            @Override
            public CompletableFuture<Void> reload(PreparationBarrier b, ResourceManager m, ProfilerFiller p, ProfilerFiller a, Executor bg, Executor game) {
                throw new ClassCastException("legacy");
            }
        };
        reload(List.of(throwsAtOnce, new Works(log))).get(5, TimeUnit.SECONDS);
        assertEquals(List.of("prepared", "applied"), log);
        assertEquals(1, LegacyProblems.count(MOD, LegacyProblems.Kind.RUNTIME_ERROR));
    }

    @Test
    void workingListenersRecordNothing() throws Exception {
        List<String> log = new ArrayList<>();
        reload(List.of(new Works(log), new Works(log))).get(5, TimeUnit.SECONDS);
        assertEquals(4, log.size());
        assertEquals(0, LegacyProblems.count(MOD, LegacyProblems.Kind.RUNTIME_ERROR));
    }

    /** Named so the test owner answers "native". */
    static final class NativeFailsApplying extends ModListener {
        NativeFailsApplying(List<String> log) {
            super(log);
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller p, ProfilerFiller a, Executor bg, Executor game) {
            return barrier.wait(null).thenRunAsync(() -> {
                throw new IllegalStateException("native");
            }, game);
        }
    }

    @Test
    void aNativeListenerKeepsFailingTheReload() {
        List<String> log = new ArrayList<>();
        CompletableFuture<List<Void>> done = reload(List.of(new Works(log), new NativeFailsApplying(log)));
        assertTrue(done.isCompletedExceptionally());
        assertFalse(LegacyProblems.count(MOD, LegacyProblems.Kind.RUNTIME_ERROR) > 0);
    }
}
