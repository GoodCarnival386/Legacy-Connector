package org.kylebeep.legacyconnector.core.client;

import java.util.AbstractMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A map of the old sound engine as legacy code holds on to it: read once by reflection and asked every tick (Mekanism keeps {@code invPlayingSounds} in a
 * static field), so it always answers from what plays now. Changes are ignored: the modern engine has its own list.
 */
public final class LiveMap<K, V> extends AbstractMap<K, V> {
    private final Supplier<Map<K, V>> now;
    private final Function<Object, V> one;

    /** {@code now}: a new copy of all entries; {@code one}: the value of one key without making that copy, null when the key is not in it. */
    public LiveMap(Supplier<Map<K, V>> now, Function<Object, V> one) {
        this.now = now;
        this.one = one;
    }

    @Override
    public Set<Entry<K, V>> entrySet() {
        return now.get().entrySet();
    }

    @Override
    public V get(Object key) {
        return one.apply(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return one.apply(key) != null;
    }

    @Override
    public V put(K key, V value) {
        return one.apply(key);
    }

    @Override
    public V remove(Object key) {
        return one.apply(key);
    }
}
