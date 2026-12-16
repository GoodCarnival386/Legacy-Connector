package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A translated mod's resource reload listener that throws fails only itself, never the whole resource reload.
 * <p>
 * A reload completes only when every listener's future does ({@code Util.sequenceFailFast}), so one listener that throws fails the reload: on the client
 * Minecraft then drops the resource packs and reloads, and on the first reload NeoForge runs every mod's setup a second time, where setup that cannot run
 * twice breaks (ATM8 client runs 12-17 stopped on the mod loading error screen this way, each time in a different mod: a model loader, a model, a shader
 * loader that asked for a path with a trailing slash); on a server the data packs do not load. A listener of a translated mod is started with a barrier
 * that notes whether it got through its preparation; when it fails, the failure is recorded on the mod (problems report, log), the listener passes the
 * barrier if it had not yet (so the other listeners' preparations still complete), and its future completes normally: only that listener's resources are
 * missing. Native mods' listeners keep their own behaviour.
 * <p>
 * Guarded in {@code SimpleReloadInstance.of} ({@code ReloadListenerContainMixin}), whose listeners answer nothing ({@code Void}); a profiled reload, a debug
 * mode whose listeners answer timing records, keeps Minecraft's behaviour.
 */
public final class ContainedReloadListener1201 {
    private ContainedReloadListener1201() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ReloadListeners");

    /** The translated mod a class belongs to, or null (native code); replaced in tests. */
    static Function<Class<?>, String> owner = org.kylepitcock.legacyconnector.v1_20_1.migrate.ModOwners1201::of;

    /** Starts {@code listener} through {@code start} (given the barrier to use) and keeps a failure of a translated mod's listener out of the reload. */
    public static CompletableFuture<Void> reload(PreparableReloadListener listener, PreparableReloadListener.PreparationBarrier barrier,
            Function<PreparableReloadListener.PreparationBarrier, CompletableFuture<Void>> start) {
        String mod = ownerOf(listener);
        if (mod == null) return start.apply(barrier);
        AtomicBoolean passed = new AtomicBoolean();
        PreparableReloadListener.PreparationBarrier noting = new PreparableReloadListener.PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T value) {
                passed.set(true);
                return barrier.wait(value);
            }
        };
        CompletableFuture<Void> started;
        try {
            started = start.apply(noting);
        } catch (RuntimeException | LinkageError | StackOverflowError e) {
            started = CompletableFuture.failedFuture(e);
        }
        if (started == null) started = CompletableFuture.completedFuture(null);
        return started.handle((value, failure) -> {
            if (failure == null) return CompletableFuture.<Void>completedFuture(value);
            Throwable cause = unwrap(failure);
            if (!(cause instanceof RuntimeException || cause instanceof LinkageError || cause instanceof StackOverflowError))
                return CompletableFuture.<Void>failedFuture(failure);   // out of memory and the like: not the mod's alone
            lost(mod, listener, cause, passed.get());
            if (passed.compareAndSet(false, true)) return barrier.wait((Void) null);
            return CompletableFuture.<Void>completedFuture(null);
        }).thenCompose(Function.identity());
    }

    private static Throwable unwrap(Throwable t) {
        while ((t instanceof CompletionException || t instanceof ExecutionException) && t.getCause() != null) t = t.getCause();
        return t;
    }

    private static String ownerOf(Object listener) {
        try {
            return owner.apply(listener.getClass());
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    private static void lost(String mod, PreparableReloadListener listener, Throwable e, boolean prepared) {
        String cls = listener.getClass().getName();
        String detail = "resource reload listener " + cls + " threw while " + (prepared ? "applying" : "preparing") + " (" + e
                + "); its resources are missing this session, the reload goes on";
        LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, mod, cls + " reload " + e.getClass().getName(), detail);
        LOG.error("Mod '{}': {}", mod, detail, e);
    }
}
