package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

/**
 * The turns of legacy renderers with static state, which run one at a time. A lock that serves its waiters in order lets a frame wait for every
 * chunk mesher that came before it, each time it takes the lock, and a frame takes it dozens of times (each HUD callback, item and tile). When many
 * chunks are meshed at once (a mod redraws the whole view, as ChromatiCraft does at each step of the player's knowledge) the game stood nearly
 * still until they were done. Here a waiting frame is always next: it waits for the block being captured and for no other. While no frame waits, a
 * mesher that comes back for its next block may take the turn at once, so the meshers do not change threads after every block.
 */
final class CaptureTurns {
    /** Guards the fields below, only for moments; never held while a renderer runs. */
    private final ReentrantLock guard = new ReentrantLock();
    private final Condition frameNext = guard.newCondition();
    private final Condition mesherNext = guard.newCondition();
    private final BooleanSupplier renderThread;
    /** Written under the guard; a thread that reads itself here has the turn, and no other thread can change that. */
    private volatile Thread holder;
    /** How often the holder has taken the turn; only the holder touches it. */
    private int depth;
    private int frames;
    private int meshers;

    CaptureTurns(BooleanSupplier renderThread) {
        this.renderThread = renderThread;
    }

    void lock() {
        Thread me = Thread.currentThread();
        if (holder == me) {
            depth++;
            return;
        }
        boolean frame = renderThread.getAsBoolean();
        guard.lock();
        try {
            if (frame) {
                frames++;
                try {
                    while (holder != null) frameNext.awaitUninterruptibly();
                } finally {
                    frames--;
                }
            } else {
                meshers++;
                try {
                    while (holder != null || frames > 0) mesherNext.awaitUninterruptibly();
                } finally {
                    meshers--;
                }
            }
            holder = me;
            depth = 1;
        } finally {
            guard.unlock();
        }
    }

    /** Whether the calling thread has the turn. */
    boolean held() {
        return holder == Thread.currentThread();
    }

    void unlock() {
        if (holder != Thread.currentThread()) throw new IllegalMonitorStateException("the turn belongs to " + holder);
        if (--depth > 0) return;
        guard.lock();
        try {
            holder = null;
            if (frames > 0) frameNext.signal();
            else if (meshers > 0) mesherNext.signal();
        } finally {
            guard.unlock();
        }
    }

    /** Frames and meshers waiting for the turn (for tests). */
    int[] waiting() {
        guard.lock();
        try {
            return new int[] {frames, meshers};
        } finally {
            guard.unlock();
        }
    }
}
