package org.kylebeep.legacyconnector.vb1_7_3;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** A registry of the layer as the writable map a Beta class had: reads follow the registry, and what a mod writes into the map stays in front of it. */
public final class LiveMapB173<K, V> extends AbstractMap<K, V> {
    private final Supplier<Map<K, V>> registry;
    private final Map<K, V> written = new LinkedHashMap<>();
    private final Set<Object> removed = new HashSet<>();

    public LiveMapB173(Supplier<Map<K, V>> registry) {
        this.registry = registry;
    }

    private synchronized Map<K, V> now() {
        Map<K, V> all = new LinkedHashMap<>(registry.get());
        all.keySet().removeAll(removed);
        all.putAll(written);
        return all;
    }

    @Override
    public synchronized V get(Object key) {
        return written.containsKey(key) ? written.get(key) : removed.contains(key) ? null : registry.get().get(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return now().containsKey(key);
    }

    @Override
    public synchronized V put(K key, V value) {
        V old = get(key);
        written.put(key, value);
        return old;
    }

    @Override
    public synchronized V remove(Object key) {
        V old = get(key);
        written.remove(key);
        removed.add(key);
        return old;
    }

    @Override
    public void clear() {
        for (K key : now().keySet()) remove(key);
    }

    @Override
    public Set<Entry<K, V>> entrySet() {
        Map<K, V> now = now();
        return new AbstractSet<>() {
            @Override
            public int size() {
                return now.size();
            }

            @Override
            public Iterator<Entry<K, V>> iterator() {
                Iterator<Entry<K, V>> all = now.entrySet().iterator();
                return new Iterator<>() {
                    private K last;

                    @Override
                    public boolean hasNext() {
                        return all.hasNext();
                    }

                    @Override
                    public Entry<K, V> next() {
                        Entry<K, V> e = all.next();
                        last = e.getKey();
                        return new SimpleEntry<>(e) {
                            @Override
                            public V setValue(V value) {
                                LiveMapB173.this.put(getKey(), value);
                                return super.setValue(value);
                            }
                        };
                    }

                    @Override
                    public void remove() {
                        all.remove();
                        LiveMapB173.this.remove(last);
                    }
                };
            }
        };
    }
}
