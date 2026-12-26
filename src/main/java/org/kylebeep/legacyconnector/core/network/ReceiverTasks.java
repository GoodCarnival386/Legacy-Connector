package org.kylebeep.legacyconnector.core.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.thread.BlockableEventLoop;

/**
 * Keeps the order a packet receiver of an old mod had. Up to 1.20.1 it ran on the network thread, so the work it gave the game thread
 * ({@code client.execute(...)}) was queued before the packets that came after it. Here the receiver runs on the game thread, in a task, where
 * the same call queues the work behind packets that already wait: a mod's own entity spawn packet was applied after the game's packet that
 * seats a player on that entity. What the receiver queues for its own thread runs right after it instead.
 */
public final class ReceiverTasks {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("LegacyConnector");
    private static final ThreadLocal<List<Runnable>> QUEUED = new ThreadLocal<>();

    private ReceiverTasks() {}

    public static void run(Runnable receiver) {
        if (QUEUED.get() != null) {
            receiver.run();
            return;
        }
        List<Runnable> queued = new ArrayList<>();
        QUEUED.set(queued);
        try {
            receiver.run();
        } finally {
            QUEUED.remove(); // what these tasks queue in turn waits its turn, as it did
            for (Runnable task : queued) {
                try {
                    task.run();
                } catch (RuntimeException e) {
                    LOGGER.error("A task a packet receiver queued failed", e);
                }
            }
        }
    }

    /** From the event loop: true when the task is kept for the receiver that is running on this loop's thread. */
    public static boolean keep(BlockableEventLoop<?> loop, Runnable task) {
        List<Runnable> queued = QUEUED.get();
        if (queued == null || !loop.isSameThread()) return false;
        queued.add(task);
        return true;
    }
}
