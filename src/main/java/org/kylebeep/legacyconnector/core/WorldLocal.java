package org.kylebeep.legacyconnector.core;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * A per-thread value that belongs to the world, dropped for every thread when the server stops. A {@link ThreadLocal} can only be cleared by its own
 * thread, and generation workers live on after a world is closed: what their last chunk left there kept that world in memory.
 */
public final class WorldLocal<T> extends ThreadLocal<T> {
    /** Only holds the threads' boxes to empty them; a box goes with its thread. */
    private final Map<Thread, AtomicReference<T>> boxes = Collections.synchronizedMap(new WeakHashMap<>());
    private final ThreadLocal<AtomicReference<T>> local = ThreadLocal.withInitial(() -> {
        AtomicReference<T> box = new AtomicReference<>();
        boxes.put(Thread.currentThread(), box);
        return box;
    });
    private final Supplier<? extends T> initial;
    private volatile long generation;

    public WorldLocal() {
        this(null);
    }

    /** {@code atLogout}: also drop all slots on logout, including slots on client workers that outlive a remote connection. */
    public WorldLocal(Supplier<? extends T> initial, boolean atLogout) {
        this(initial);
        if (atLogout) WorldStateReset.onClientLogout(this::dropAll);
    }

    public WorldLocal(Supplier<? extends T> initial) {
        this.initial = initial;
        WorldStateReset.onServerStopped(this::dropAll);
    }

    @Override
    public T get() {
        AtomicReference<T> box = local.get();
        T value = box.get();
        if (value == null && initial != null) {
            long started = generation;
            T made = initial.get();
            synchronized (boxes) {
                // Do not republish a value made by a supplier that was already running at shutdown.
                if (started != generation) return made; // usable by the already-running call, never by its successor
                box.compareAndSet(null, made);
                value = box.get();
            }
        }
        return value;
    }

    @Override
    public void set(T value) {
        local.get().set(value);
    }

    /** Capture before reading world state, starting a computation, or saving a value for a nested scope to restore. */
    public long generation() {
        return generation;
    }

    /** Publish only if this work still belongs to the current generation. Does not cancel the caller's computation. */
    public void setIfCurrent(long started, T value) {
        synchronized (boxes) {
            if (started == generation) local.get().set(value);
        }
    }

    @Override
    public void remove() {
        local.get().set(null);
    }

    /** Empties every thread's value and invalidates outstanding generation tokens. */
    public void dropAll() {
        synchronized (boxes) {
            generation++;
            boxes.values().forEach(box -> box.set(null));
        }
    }
}
