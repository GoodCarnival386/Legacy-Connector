package org.kylebeep.legacyconnector.v1_12_2.bridge;

import com.google.common.collect.BiMap;
import java.util.AbstractMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * A plain map over a {@link BiMap}: several keys may stand for one value, as in the plain block to item map Forge handed out before 1.9 (a slab block and its
 * double slab share one item). The first key of a value stays in the {@code BiMap}, later ones beside it; both are read here.
 */
public final class ManyKeysMap<K, V> extends AbstractMap<K, V> {
    private final BiMap<K, V> base;
    private final Map<K, V> more = new IdentityHashMap<>();

    public ManyKeysMap(BiMap<K, V> base) {
        this.base = base;
    }

    @Override
    public V get(Object key) {
        synchronized (base) {
            V value = base.get(key);
            return value != null ? value : more.get(key);
        }
    }

    @Override
    public boolean containsKey(Object key) {
        return get(key) != null;
    }

    @Override
    public V put(K key, V value) {
        synchronized (base) {
            V old = get(key);
            K holder = base.inverse().get(value);
            if (holder != null && holder != key) {
                base.remove(key);
                more.put(key, value);
            } else {
                more.remove(key);
                base.forcePut(key, value);
            }
            return old;
        }
    }

    @Override
    public V remove(Object key) {
        synchronized (base) {
            V value = base.remove(key);
            V other = more.remove(key);
            return value != null ? value : other;
        }
    }

    /** A copy: changes go through {@link #put} and {@link #remove}. */
    @Override
    public Set<Entry<K, V>> entrySet() {
        synchronized (base) {
            Map<K, V> all = new LinkedHashMap<>(base);
            all.putAll(more);
            return java.util.Collections.unmodifiableMap(all).entrySet();
        }
    }
}
