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

    public WorldLocal() {
        this(null);
    }

    /** {@code atLogout}: the client's thread drops its value too when the player leaves a world, which may be another server's. */
    public WorldLocal(Supplier<? extends T> initial, boolean atLogout) {
        this(initial);
        if (atLogout) WorldStateReset.onClientLogout(this::remove);
    }

    public WorldLocal(Supplier<? extends T> initial) {
        this.initial = initial;
        WorldStateReset.onServerStopped(this::dropAll);
    }

    @Override
    public T get() {
        AtomicReference<T> box = local.get();
        T value = box.get();
        if (value == null && initial != null) box.set(value = initial.get());
        return value;
    }

    @Override
    public void set(T value) {
        local.get().set(value);
    }

    @Override
    public void remove() {
        local.get().set(null);
    }

    /** Empties every thread's value; the stopped server's workers have finished its chunks. */
    public void dropAll() {
        synchronized (boxes) {
            boxes.values().forEach(box -> box.set(null));
        }
    }
}
