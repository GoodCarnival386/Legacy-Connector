package org.kylebeep.legacyconnector.core;

import com.google.common.collect.BiMap;
import com.google.common.collect.ForwardingMap;
import com.google.common.collect.ForwardingSet;
import java.util.AbstractCollection;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Live views of the tables legacy loaders kept as fields (Forge's registry maps, FML's entity tables, a chunk's tile entities) over the
 * layer's own stores. A view reads the store on every call, so a mod that keeps the reference sees later changes, and its writes go to the
 * store through the given callbacks: putting an entry registers it, removing one removes it from the store.
 */
public final class LiveMaps {
    private LiveMaps() {}

    /** A map view (a {@code HashMap}): {@code read} answers the current contents, {@code put} and {@code remove} change the store. */
    public static <K, V> Map<K, V> map(Supplier<Map<K, V>> read, BiConsumer<K, V> put, Consumer<K> remove) {
        return new LiveMap<>(read, put, remove);
    }

    /** A bimap view; its inverse is live and writable too. */
    public static <K, V> BiMap<K, V> biMap(Supplier<BiMap<K, V>> read, BiConsumer<K, V> put, Consumer<K> remove) {
        return new LiveBiMap<>(read, put, remove);
    }

    /**
     * A {@code HashMap}, as each of the tables behind it was: mods cast it and clone it (Mekanism walks {@code (HashMap) chunk.getTileEntityMap()}'s
     * clone on every chunk load). The HashMap's own table stays empty; every method answers from the store. Walks go over the entries of the moment
     * they began, and what they remove or set reaches the store.
     */
    private static final class LiveMap<K, V> extends HashMap<K, V> {
        private final transient Supplier<Map<K, V>> read;
        private final transient BiConsumer<K, V> put;
        private final transient Consumer<K> remove;

        LiveMap(Supplier<Map<K, V>> read, BiConsumer<K, V> put, Consumer<K> remove) {
            this.read = read;
            this.put = put;
            this.remove = remove;
        }

        private Map<K, V> now() {
            Map<K, V> m = read.get();
            return m == null ? Map.of() : m;
        }

        @Override public int size() {
            return now().size();
        }

        @Override public boolean isEmpty() {
            return now().isEmpty();
        }

        @Override public boolean containsKey(Object key) {
            return key != null && now().containsKey(key);
        }

        @Override public boolean containsValue(Object value) {
            return value != null && now().containsValue(value);
        }

        @Override public V get(Object key) {
            return key == null ? null : now().get(key);
        }

        @Override public V getOrDefault(Object key, V other) {
            V v = get(key);
            return v == null ? other : v;
        }

        @Override public V put(K key, V value) {
            V old = get(key);
            put.accept(key, value);
            return old;
        }

        @Override public void putAll(Map<? extends K, ? extends V> map) {
            for (var e : new ArrayList<>(map.entrySet())) put(e.getKey(), e.getValue());
        }

        @SuppressWarnings("unchecked")
        @Override public V remove(Object key) {
            Map<K, V> m = now();
            if (key == null || !m.containsKey(key)) return null;
            V old = m.get(key);
            remove.accept((K) key);
            return old;
        }

        @Override public boolean remove(Object key, Object value) {
            if (!containsKey(key) || !Objects.equals(get(key), value)) return false;
            remove(key);
            return true;
        }

        @Override public void clear() {
            for (K key : new ArrayList<>(now().keySet())) remove.accept(key);
        }

        @Override public V putIfAbsent(K key, V value) {
            V old = get(key);
            if (old == null) put(key, value);
            return old;
        }

        @Override public V replace(K key, V value) {
            return containsKey(key) ? put(key, value) : null;
        }

        @Override public boolean replace(K key, V old, V value) {
            if (!containsKey(key) || !Objects.equals(get(key), old)) return false;
            put(key, value);
            return true;
        }

        @Override public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v == null && (v = make.apply(key)) != null) put(key, v);
            return v;
        }

        @Override public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> change) {
            return get(key) == null ? null : compute(key, change);
        }

        @Override public V compute(K key, BiFunction<? super K, ? super V, ? extends V> change) {
            return store(key, change.apply(key, get(key)));
        }

        @Override public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> join) {
            V old = get(key);
            return store(key, old == null ? value : join.apply(old, value));
        }

        private V store(K key, V value) {
            if (value == null) remove(key);
            else put(key, value);
            return value;
        }

        @Override public void forEach(BiConsumer<? super K, ? super V> action) {
            new LinkedHashMap<>(now()).forEach(action);
        }

        @Override public void replaceAll(BiFunction<? super K, ? super V, ? extends V> change) {
            new LinkedHashMap<>(now()).forEach((k, v) -> put(k, change.apply(k, v)));
        }

        /** A plain map of the moment, as a HashMap's clone was: what a mod does to it stays there. */
        @Override public Object clone() {
            return new HashMap<>(now());
        }

        /** The entries of now; removing at the walk's place removes it from the store. */
        private <T> Iterator<T> walk(Function<Map.Entry<K, V>, T> part) {
            Iterator<Map.Entry<K, V>> it = new ArrayList<>(now().entrySet()).iterator();
            return new Iterator<>() {
                private Map.Entry<K, V> last;

                @Override public boolean hasNext() {
                    return it.hasNext();
                }

                @Override public T next() {
                    return part.apply(last = it.next());
                }

                @Override public void remove() {
                    if (last == null) throw new IllegalStateException();
                    LiveMap.this.remove(last.getKey());
                    last = null;
                }
            };
        }

        @Override public Set<K> keySet() {
            return new AbstractSet<>() {
                @Override public Iterator<K> iterator() {
                    return walk(Map.Entry::getKey);
                }

                @Override public int size() {
                    return LiveMap.this.size();
                }

                @Override public boolean contains(Object key) {
                    return containsKey(key);
                }

                @Override public boolean remove(Object key) {
                    boolean had = containsKey(key);
                    LiveMap.this.remove(key);
                    return had;
                }

                @Override public void clear() {
                    LiveMap.this.clear();
                }
            };
        }

        @Override public Collection<V> values() {
            return new AbstractCollection<>() {
                @Override public Iterator<V> iterator() {
                    return walk(Map.Entry::getValue);
                }

                @Override public int size() {
                    return LiveMap.this.size();
                }

                @Override public void clear() {
                    LiveMap.this.clear();
                }
            };
        }

        @Override public Set<Map.Entry<K, V>> entrySet() {
            return new AbstractSet<>() {
                @Override public Iterator<Map.Entry<K, V>> iterator() {
                    return walk(e -> new AbstractMap.SimpleEntry<>(e.getKey(), e.getValue()) {
                        @Override public V setValue(V value) {
                            LiveMap.this.put(getKey(), value);
                            return super.setValue(value);
                        }
                    });
                }

                @Override public int size() {
                    return LiveMap.this.size();
                }

                @Override public boolean contains(Object o) {
                    return o instanceof Map.Entry<?, ?> e && containsKey(e.getKey()) && Objects.equals(LiveMap.this.get(e.getKey()), e.getValue());
                }

                @Override public boolean remove(Object o) {
                    return o instanceof Map.Entry<?, ?> e && LiveMap.this.remove(e.getKey(), e.getValue());
                }

                @Override public void clear() {
                    LiveMap.this.clear();
                }
            };
        }
    }

    private static final class LiveBiMap<K, V> extends ForwardingMap<K, V> implements BiMap<K, V> {
        private final Supplier<BiMap<K, V>> read;
        private final BiConsumer<K, V> put;
        private final Consumer<K> remove;

        LiveBiMap(Supplier<BiMap<K, V>> read, BiConsumer<K, V> put, Consumer<K> remove) {
            this.read = read;
            this.put = put;
            this.remove = remove;
        }

        @Override protected BiMap<K, V> delegate() {
            BiMap<K, V> m = read.get();
            return m == null ? com.google.common.collect.ImmutableBiMap.of() : m;
        }

        @Override public V put(K key, V value) {
            V old = get(key);
            put.accept(key, value);
            return old;
        }

        @Override public V forcePut(K key, V value) {
            return put(key, value);
        }

        @Override public void putAll(Map<? extends K, ? extends V> map) {
            for (var e : map.entrySet()) put(e.getKey(), e.getValue());
        }

        @SuppressWarnings("unchecked")
        @Override public V remove(Object key) {
            V old = get(key);
            if (old != null || containsKey(key)) remove.accept((K) key);
            return old;
        }

        @Override public void clear() {
            for (K key : new java.util.ArrayList<>(delegate().keySet())) remove.accept(key);
        }

        @Override public Set<K> keySet() {
            return new LiveKeys<>(this, () -> delegate().keySet());
        }

        @Override public Set<V> values() {
            return delegate().values();
        }

        @Override public BiMap<V, K> inverse() {
            return new LiveBiMap<>(() -> delegate().inverse(), (v, k) -> put.accept(k, v), v -> {
                K key = delegate().inverse().get(v);
                if (key != null) remove.accept(key);
            });
        }
    }

    /** A key set whose removals remove the entry from the map. */
    private static final class LiveKeys<K> extends ForwardingSet<K> {
        private final Map<K, ?> map;
        private final Supplier<Set<K>> keys;

        LiveKeys(Map<K, ?> map, Supplier<Set<K>> keys) {
            this.map = map;
            this.keys = keys;
        }

        @Override protected Set<K> delegate() {
            return new java.util.LinkedHashSet<>(keys.get());
        }

        @Override public boolean remove(Object key) {
            boolean had = map.containsKey(key);
            map.remove(key);
            return had;
        }

        @Override public java.util.Iterator<K> iterator() {
            java.util.Iterator<K> it = delegate().iterator();
            return new java.util.Iterator<>() {
                K last;

                @Override public boolean hasNext() {
                    return it.hasNext();
                }

                @Override public K next() {
                    return last = it.next();
                }

                @Override public void remove() {
                    map.remove(last);
                }
            };
        }
    }
}
