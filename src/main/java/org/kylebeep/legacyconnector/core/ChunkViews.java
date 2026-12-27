package org.kylebeep.legacyconnector.core;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * The legacy views of the chunks a world was asked for lately, one per place in a square of 16 by 16 chunks. A view is only the answer for the very
 * chunk object it was made for, so a chunk loaded again gets a new one; both are held weakly, so an unloaded chunk is not kept. For any thread.
 */
public final class ChunkViews<V> {
    private record Entry<V>(WeakReference<Object> chunk, WeakReference<V> view) {}

    private volatile AtomicReferenceArray<Entry<V>> entries;

    public V get(Object chunk, int cx, int cz) {
        var all = entries;
        Entry<V> e = all == null ? null : all.get(slot(cx, cz));
        return e != null && e.chunk().get() == chunk ? e.view().get() : null;
    }

    public void put(Object chunk, int cx, int cz, V view) {
        var all = entries;
        if (all == null) entries = all = new AtomicReferenceArray<>(256); // a generation step's own world asks for a few chunks or none
        all.set(slot(cx, cz), new Entry<>(new WeakReference<>(chunk), new WeakReference<>(view)));
    }

    private static int slot(int cx, int cz) {
        return cx & 15 | (cz & 15) << 4;
    }
}
