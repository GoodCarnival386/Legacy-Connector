package org.kylebeep.legacyconnector.core.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectFunction;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectFunction;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Maps a legacy mod's block or item model keeps its quads in, with a lock on every call. Chunks are meshed on several threads at once and all of them ask the
 * same model, so an ordinary map that one thread grows while another reads or fills it breaks: Thermal's fluid quads threw
 * {@code ArrayIndexOutOfBoundsException} out of the map and the game crashed. The loader ({@code ModelCaches}) puts these in place of the maps a model class
 * makes for its own fields; each is a subclass of the map it replaces, so fields, casts and calls stay as they are.
 * <p>
 * Not covered: walking over a map ({@code entrySet}, {@code keySet}, {@code values}) while another thread fills it.
 */
public final class ModelCacheMaps {
    private ModelCacheMaps() {}

    /** {@link HashMap}. */
    public static final class Hash<K, V> extends HashMap<K, V> {
        public Hash() {
            super();
        }

        public Hash(int capacity) {
            super(capacity);
        }

        public Hash(int capacity, float load) {
            super(capacity, load);
        }

        public Hash(Map<? extends K, ? extends V> from) {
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
        public synchronized V getOrDefault(Object key, V other) {
            V v = super.get(key);
            return v != null || super.containsKey(key) ? v : other;
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            V v = super.get(key);
            if (v == null) super.put(key, value);
            return v;
        }

        /** The value is made outside the lock: making a model can take other locks. Two threads may make it; the first one stored is used by both. */
        @Override
        public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v != null) return v;
            V made = make.apply(key);
            if (made == null) return null;
            V first = putIfAbsent(key, made);
            return first != null ? first : made;
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized void forEach(BiConsumer<? super K, ? super V> f) {
            super.forEach(f);
        }
    }

    /** {@link LinkedHashMap}. */
    public static final class Linked<K, V> extends LinkedHashMap<K, V> {
        public Linked() {
            super();
        }

        public Linked(int capacity) {
            super(capacity);
        }

        public Linked(int capacity, float load) {
            super(capacity, load);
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
        public synchronized V getOrDefault(Object key, V other) {
            V v = super.get(key);
            return v != null || super.containsKey(key) ? v : other;
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            V v = super.get(key);
            if (v == null) super.put(key, value);
            return v;
        }

        /** The value is made outside the lock: making a model can take other locks. Two threads may make it; the first one stored is used by both. */
        @Override
        public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v != null) return v;
            V made = make.apply(key);
            if (made == null) return null;
            V first = putIfAbsent(key, made);
            return first != null ? first : made;
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized void forEach(BiConsumer<? super K, ? super V> f) {
            super.forEach(f);
        }
    }

    /** {@link IdentityHashMap}. */
    public static final class Identity<K, V> extends IdentityHashMap<K, V> {
        public Identity() {
            super();
        }

        public Identity(int capacity) {
            super(capacity);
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
        public synchronized V getOrDefault(Object key, V other) {
            V v = super.get(key);
            return v != null || super.containsKey(key) ? v : other;
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            V v = super.get(key);
            if (v == null) super.put(key, value);
            return v;
        }

        /** The value is made outside the lock: making a model can take other locks. Two threads may make it; the first one stored is used by both. */
        @Override
        public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v != null) return v;
            V made = make.apply(key);
            if (made == null) return null;
            V first = putIfAbsent(key, made);
            return first != null ? first : made;
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized void forEach(BiConsumer<? super K, ? super V> f) {
            super.forEach(f);
        }
    }

    /** {@link WeakHashMap}. */
    public static final class Weak<K, V> extends WeakHashMap<K, V> {
        public Weak() {
            super();
        }

        public Weak(int capacity) {
            super(capacity);
        }

        public Weak(int capacity, float load) {
            super(capacity, load);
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
        public synchronized V getOrDefault(Object key, V other) {
            V v = super.get(key);
            return v != null || super.containsKey(key) ? v : other;
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            V v = super.get(key);
            if (v == null) super.put(key, value);
            return v;
        }

        /** The value is made outside the lock: making a model can take other locks. Two threads may make it; the first one stored is used by both. */
        @Override
        public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v != null) return v;
            V made = make.apply(key);
            if (made == null) return null;
            V first = putIfAbsent(key, made);
            return first != null ? first : made;
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized void forEach(BiConsumer<? super K, ? super V> f) {
            super.forEach(f);
        }
    }

    /** {@link TreeMap}. */
    public static final class Tree<K, V> extends TreeMap<K, V> {
        public Tree() {
            super();
        }

        public Tree(java.util.Comparator<? super K> order) {
            super(order);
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
        public synchronized V getOrDefault(Object key, V other) {
            V v = super.get(key);
            return v != null || super.containsKey(key) ? v : other;
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            V v = super.get(key);
            if (v == null) super.put(key, value);
            return v;
        }

        /** The value is made outside the lock: making a model can take other locks. Two threads may make it; the first one stored is used by both. */
        @Override
        public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
            V v = get(key);
            if (v != null) return v;
            V made = make.apply(key);
            if (made == null) return null;
            V first = putIfAbsent(key, made);
            return first != null ? first : made;
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }

        @Override
        public synchronized void forEach(BiConsumer<? super K, ? super V> f) {
            super.forEach(f);
        }
    }

    /** {@link Object2ObjectOpenHashMap}. */
    public static final class Open<K, V> extends Object2ObjectOpenHashMap<K, V> {
        public Open() {
            super();
        }

        public Open(int capacity) {
            super(capacity);
        }

        public Open(int capacity, float load) {
            super(capacity, load);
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
        public synchronized V getOrDefault(Object key, V other) {
            return super.getOrDefault(key, other);
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            return super.putIfAbsent(key, value);
        }

        /** Made outside the lock, see {@link Hash#computeIfAbsent}. */
        @Override
        public V computeIfAbsent(K key, Object2ObjectFunction<? super K, ? extends V> make) {
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
            }
            if (!make.containsKey(key)) return defaultReturnValue();
            V made = make.get(key);
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
                super.put(key, made);
                return made;
            }
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }
    }

    /** {@link Object2ObjectOpenCustomHashMap}. */
    public static final class OpenCustom<K, V> extends Object2ObjectOpenCustomHashMap<K, V> {
        public OpenCustom(it.unimi.dsi.fastutil.Hash.Strategy<? super K> strategy) {
            super(strategy);
        }

        public OpenCustom(int capacity, it.unimi.dsi.fastutil.Hash.Strategy<? super K> strategy) {
            super(capacity, strategy);
        }

        public OpenCustom(int capacity, float load, it.unimi.dsi.fastutil.Hash.Strategy<? super K> strategy) {
            super(capacity, load, strategy);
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
        public synchronized V getOrDefault(Object key, V other) {
            return super.getOrDefault(key, other);
        }

        @Override
        public synchronized V put(K key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends K, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(K key, V value) {
            return super.putIfAbsent(key, value);
        }

        /** Made outside the lock, see {@link ModelCacheMaps.Hash#computeIfAbsent}. */
        @Override
        public V computeIfAbsent(K key, Object2ObjectFunction<? super K, ? extends V> make) {
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
            }
            if (!make.containsKey(key)) return defaultReturnValue();
            V made = make.get(key);
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
                super.put(key, made);
                return made;
            }
        }

        @Override
        public synchronized V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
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
        public synchronized int size() {
            return super.size();
        }
    }

    /** {@link Int2ObjectOpenHashMap}. */
    public static final class IntOpen<V> extends Int2ObjectOpenHashMap<V> {
        public IntOpen() {}

        public IntOpen(int expected) {
            super(expected);
        }

        public IntOpen(int expected, float load) {
            super(expected, load);
        }

        @Override
        public synchronized V get(int key) {
            return super.get(key);
        }

        @Override
        public synchronized boolean containsKey(int key) {
            return super.containsKey(key);
        }

        @Override
        public synchronized V getOrDefault(int key, V other) {
            return super.getOrDefault(key, other);
        }

        @Override
        public synchronized V put(int key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized void putAll(Map<? extends Integer, ? extends V> m) {
            super.putAll(m);
        }

        @Override
        public synchronized V putIfAbsent(int key, V value) {
            return super.putIfAbsent(key, value);
        }

        /** Made outside the lock, see {@link Hash#computeIfAbsent}. */
        @Override
        public V computeIfAbsent(int key, IntFunction<? extends V> make) {
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
            }
            return first(key, make.apply(key));
        }

        @Override
        public V computeIfAbsent(int key, Int2ObjectFunction<? extends V> make) {
            synchronized (this) {
                if (super.containsKey(key)) return super.get(key);
            }
            return make.containsKey(key) ? first(key, make.get(key)) : defaultReturnValue();
        }

        private synchronized V first(int key, V made) {
            if (super.containsKey(key)) return super.get(key);
            super.put(key, made);
            return made;
        }

        @Override
        public synchronized V computeIfPresent(int key, BiFunction<? super Integer, ? super V, ? extends V> f) {
            return super.computeIfPresent(key, f);
        }

        @Override
        public synchronized V compute(int key, BiFunction<? super Integer, ? super V, ? extends V> f) {
            return super.compute(key, f);
        }

        @Override
        public synchronized V merge(int key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            return super.merge(key, value, f);
        }

        @Override
        public synchronized V remove(int key) {
            return super.remove(key);
        }

        @Override
        public synchronized void clear() {
            super.clear();
        }

        @Override
        public synchronized int size() {
            return super.size();
        }
    }

    /** {@link Int2ObjectArrayMap}: its other calls (putIfAbsent, computeIfAbsent, ...) are made of these. */
    public static final class IntArray<V> extends Int2ObjectArrayMap<V> {
        public IntArray() {}

        public IntArray(int capacity) {
            super(capacity);
        }

        @Override
        public synchronized V get(int key) {
            return super.get(key);
        }

        @Override
        public synchronized boolean containsKey(int key) {
            return super.containsKey(key);
        }

        @Override
        public synchronized V put(int key, V value) {
            return super.put(key, value);
        }

        @Override
        public synchronized V remove(int key) {
            return super.remove(key);
        }

        @Override
        public synchronized void clear() {
            super.clear();
        }

        @Override
        public synchronized int size() {
            return super.size();
        }
    }
}
