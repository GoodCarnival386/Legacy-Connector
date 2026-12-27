package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * A hash map (null values allowed) that several threads read and write. {@link #forEach} goes through a copy and holds no lock while the action runs: what is
 * called there may wait for a thread that wants the map.
 */
public final class SharedMap<K, V> extends HashMap<K, V> {
    private static final long serialVersionUID = 1L;

    public SharedMap(Map<? extends K, ? extends V> from) {
        super(from);
    }

    @Override
    public synchronized V get(Object key) {
        return super.get(key);
    }

    @Override
    public synchronized boolean containsKey(Object key) {
        return super.containsKey(key);
    }

    @Override
    public synchronized V put(K key, V value) {
        return super.put(key, value);
    }

    @Override
    public synchronized V remove(Object key) {
        return super.remove(key);
    }

    @Override
    public synchronized void clear() {
        super.clear();
    }

    @Override
    public void forEach(BiConsumer<? super K, ? super V> action) {
        ArrayList<Map.Entry<K, V>> now;
        synchronized (this) {
            now = new ArrayList<>(size());
            super.forEach((k, v) -> now.add(new java.util.AbstractMap.SimpleImmutableEntry<>(k, v)));
        }
        for (Map.Entry<K, V> e : now) action.accept(e.getKey(), e.getValue());
    }
}
