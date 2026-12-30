package org.kylebeep.legacyconnector.compat.emi;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Runs something on another thread and waits for it, also when that thread throws its queue away: the game does so when a world is left. */
final class OnThread {
    private OnThread() {}

    static void run(Executor queue, Runnable task, long againMillis) {
        var begun = new AtomicBoolean();
        var done = new CompletableFuture<Void>();
        Runnable once = () -> {
            if (!begun.compareAndSet(false, true)) return;
            try {
                task.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        };
        queue.execute(once);
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    done.get(againMillis, TimeUnit.MILLISECONDS);
                    return;
                } catch (TimeoutException e) {
                    if (!begun.get()) queue.execute(once); // still waiting, or dropped: a second one does nothing
                } catch (InterruptedException e) {
                    interrupted = true;
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof RuntimeException r) throw r;
                    if (e.getCause() instanceof Error r) throw r;
                    throw new IllegalStateException(e.getCause());
                }
            }
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
