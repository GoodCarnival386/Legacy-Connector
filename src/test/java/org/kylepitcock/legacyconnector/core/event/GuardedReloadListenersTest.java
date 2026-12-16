package org.kylepitcock.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import org.junit.jupiter.api.Test;

class GuardedReloadListenersTest {
    private static final Map<String, String> OWNERS = Map.of("somemod", "somemod", "legacyconnector", "legacyconnector");

    private static StackTraceElement frame(String module, String cls) {
        return new StackTraceElement("TRANSFORMER", module, "1.0", cls, "run", "X.java", 1);
    }

    private static Throwable thrownAt(String message, StackTraceElement... frames) {
        Throwable t = new IllegalStateException(message);
        t.setStackTrace(frames);
        return t;
    }

    @Test
    void blamesTheTranslatedModOnTheInnermostCause() {
        Throwable cause = thrownAt("inner", frame("minecraft", "net.minecraft.client.Foo"), frame("somemod", "com.example.Model"));
        Throwable outer = new java.util.concurrent.CompletionException(cause);
        outer.setStackTrace(new StackTraceElement[] {frame("minecraft", "net.minecraft.client.Minecraft")});
        assertEquals("somemod", GuardedReloadListeners.blame(outer, OWNERS::get));
    }

    @Test
    void blamesTheLayerAndLooksAtSuppressedExceptions() {
        Throwable outer = thrownAt("outer", frame("minecraft", "net.minecraft.client.Minecraft"));
        outer.addSuppressed(thrownAt("suppressed", frame("legacyconnector", "org.kylepitcock.legacyconnector.X")));
        assertEquals("legacyconnector", GuardedReloadListeners.blame(outer, OWNERS::get));
    }

    @Test
    void aFailureOutsideModCodeIsNotBlamed() {
        Throwable t = thrownAt("bad pack", frame("minecraft", "net.minecraft.client.renderer.texture.SpriteLoader"), frame(null, "java.lang.Thread"));
        assertNull(GuardedReloadListeners.blame(t, OWNERS::get));
        assertNull(GuardedReloadListeners.blame(null, OWNERS::get));
    }

    private static final class Throwing implements PreparableReloadListener {
        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources, ProfilerFiller preparationsProfiler,
                ProfilerFiller reloadProfiler, Executor backgroundExecutor, Executor gameExecutor) {
            throw new IllegalStateException("broken listener");
        }
    }

    private static final class FailsAfterBarrier implements PreparableReloadListener {
        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources, ProfilerFiller preparationsProfiler,
                ProfilerFiller reloadProfiler, Executor backgroundExecutor, Executor gameExecutor) {
            return barrier.wait(null).thenRun(() -> {
                throw new IllegalStateException("fails in apply");
            });
        }
    }

    private static CompletableFuture<Void> run(PreparableReloadListener listener, AtomicInteger waits) {
        PreparableReloadListener.PreparationBarrier barrier = new PreparableReloadListener.PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T value) {
                waits.incrementAndGet();
                return CompletableFuture.completedFuture(value);
            }
        };
        return listener.reload(barrier, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE, Runnable::run, Runnable::run);
    }

    @Test
    void aThrowingListenerCompletesAndPassesTheBarrierOnce() throws Exception {
        AtomicInteger waits = new AtomicInteger();
        run(GuardedReloadListeners.guardFor(new Throwing(), "somemod"), waits).get(5, TimeUnit.SECONDS);
        assertEquals(1, waits.get());
        AtomicInteger late = new AtomicInteger();
        run(GuardedReloadListeners.guardFor(new FailsAfterBarrier(), "somemod"), late).get(5, TimeUnit.SECONDS);
        assertEquals(1, late.get());
    }

    @Test
    void theSameListenerGuardedTwiceIsOneListener() {
        PreparableReloadListener raw = new Throwing();
        PreparableReloadListener a = GuardedReloadListeners.guardFor(raw, "somemod");
        PreparableReloadListener b = GuardedReloadListeners.guardFor(raw, "somemod");
        assertNotSame(a, b);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertSame(a, GuardedReloadListeners.guardFor(a, "somemod"));
        assertTrue(new java.util.ArrayList<>(java.util.List.of(a)).contains(b));
    }
}
