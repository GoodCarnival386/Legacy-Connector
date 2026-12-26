package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayDeque;
import java.util.function.IntSupplier;
import org.slf4j.LoggerFactory;

/**
 * Blocks told from a mod's code that a neighbour changed ({@code World.updateObservingBlocksAt}, {@code observedNeighborChanged}). 1.12.2 called them
 * one inside the other: two watching blocks that answer a change with a change of their own ran until the stack was full. What the modern game does
 * with its own neighbour updates is done here: a change reported while another is being told waits its turn, and after the server's limit
 * ({@code max-chained-neighbor-updates}) the rest of the chain is dropped. The other way to {@code observedNeighborChange}, a block's
 * {@code updateShape}, already runs in the game's queue.
 */
public final class ObservedChanges1122 {
    private static final ThreadLocal<Chain> CHAIN = ThreadLocal.withInitial(Chain::new);
    private static int dropped;

    private static final class Chain {
        final ArrayDeque<Runnable> waiting = new ArrayDeque<>();
        boolean running, reported;
        int count, limit;
    }

    private ObservedChanges1122() {}

    /** Tells now, or after the change being told on this thread; {@code limit} (none when negative), asked once for a chain, counts all of it. */
    public static void tell(IntSupplier limit, Runnable change) {
        Chain chain = CHAIN.get();
        if (chain.running) {
            if (chain.count == 1) chain.limit = limit.getAsInt();
            if (chain.limit < 0 || chain.count < chain.limit) {
                chain.count++;
                chain.waiting.add(change);
            } else if (!chain.reported) {
                chain.reported = true;
                if (dropped++ < 5) LoggerFactory.getLogger("LegacyConnector/Blocks").error("Too many chained observed changes (limit {}), the rest is skipped", chain.limit);
            }
            return;
        }
        chain.running = true;
        chain.count = 1;
        try {
            change.run();
            for (Runnable next; (next = chain.waiting.poll()) != null; ) next.run();
        } finally {
            CHAIN.remove();
        }
    }
}
