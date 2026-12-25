package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

/**
 * The turns of legacy renderers with static state, which run one at a time. A lock that serves its waiters in order lets a frame wait for every
 * chunk mesher that came before it, each time it takes the lock, and a frame takes it dozens of times (each HUD callback, item and tile). When many
 * chunks are meshed at once (a mod redraws the whole view, as ChromatiCraft does at each step of the player's knowledge) the game stood nearly
 * still until they were done. Here the meshers queue among themselves first and only one of them waits for the turn: the render thread waits for
 * the block being captured and at most one more. The meshers lose nothing, one of them is always next.
 */
final class CaptureTurns {
    private final ReentrantLock turn = new ReentrantLock(true);
    private final ReentrantLock meshers = new ReentrantLock(true);
    private final BooleanSupplier renderThread;

    CaptureTurns(BooleanSupplier renderThread) {
        this.renderThread = renderThread;
    }

    void lock() {
        // who has the turn already never queues again: the mesher that is next holds the other lock while it waits for this one
        if (turn.isHeldByCurrentThread() || renderThread.getAsBoolean()) {
            turn.lock();
            return;
        }
        meshers.lock();
        try {
            turn.lock();
        } finally {
            meshers.unlock();
        }
    }

    void unlock() {
        turn.unlock();
    }

    /** Threads waiting for the turn itself, and meshers waiting to be next (for tests). */
    int[] waiting() {
        return new int[] {turn.getQueueLength(), meshers.getQueueLength()};
    }
}
