package org.kylebeep.legacyconnector.core;

import java.util.AbstractCollection;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * What a legacy accessor hands out where the old game handed out its own collection (the active effects of a mob): read as it was at the call, while
 * taking something out of it, or putting something into the map, reaches the game. Old mods clear effects with {@code getActivePotionEffects().clear()} or
 * an iterator's {@code remove()}.
 */
public final class LiveView {
    private LiveView() {}

    /** The elements, {@code removed} being told of each one that is taken out. */
    public static <E> Collection<E> of(List<E> elements, Consumer<? super E> removed) {
        return new AbstractCollection<>() {
            @Override
            public Iterator<E> iterator() {
                return telling(elements.iterator(), removed);
            }

            @Override
            public int size() {
                return elements.size();
            }
        };
    }

    private static <E> Iterator<E> telling(Iterator<E> of, Consumer<? super E> removed) {
        return new Iterator<>() {
            private E last;

            @Override
            public boolean hasNext() {
                return of.hasNext();
            }

            @Override
            public E next() {
                return last = of.next();
            }

            @Override
            public void remove() {
                of.remove();
                removed.accept(last);
            }
        };
    }

    /** The same as a map (a {@code HashMap}, which mods cast it to). */
    public static final class Mapped<K, V> extends LinkedHashMap<K, V> {
        private final transient Consumer<? super V> added, removed;

        /** An empty one; {@link #hold} fills it without telling the game. */
        public Mapped(Consumer<? super V> added, Consumer<? super V> removed) {
            this.added = added;
            this.removed = removed;
        }

        public void hold(K key, V value) {
            super.put(key, value);
        }

        @Override
        public V put(K key, V value) {
            V old = super.put(key, value);
            added.accept(value);
            return old;
        }

        @Override
        public void putAll(Map<? extends K, ? extends V> from) {
            from.forEach(this::put);
        }

        @Override
        public V putIfAbsent(K key, V value) {
            V old = get(key);
            if (old == null) put(key, value);
            return old;
        }

        @Override
        public V remove(Object key) {
            V old = super.remove(key);
            if (old != null) removed.accept(old);
            return old;
        }

        @Override
        public boolean remove(Object key, Object value) {
            V old = get(key);
            if (old == null || !old.equals(value)) return false;
            remove(key);
            return true;
        }

        @Override
        public void clear() {
            List<V> all = List.copyOf(super.values());
            super.clear();
            all.forEach(removed);
        }

        @Override
        public Collection<V> values() {
            Collection<V> held = super.values();
            return new AbstractCollection<>() {
                @Override
                public Iterator<V> iterator() {
                    return telling(held.iterator(), removed);
                }

                @Override
                public int size() {
                    return held.size();
                }
            };
        }

        @Override
        public Set<Map.Entry<K, V>> entrySet() {
            Set<Map.Entry<K, V>> held = super.entrySet();
            return new AbstractSet<>() {
                @Override
                public Iterator<Map.Entry<K, V>> iterator() {
                    return telling(held.iterator(), e -> removed.accept(e.getValue()));
                }

                @Override
                public int size() {
                    return held.size();
                }
            };
        }

        @Override
        public Set<K> keySet() {
            Set<Map.Entry<K, V>> entries = entrySet();
            return new AbstractSet<>() {
                @Override
                public Iterator<K> iterator() {
                    Iterator<Map.Entry<K, V>> each = entries.iterator();
                    return new Iterator<>() {
                        @Override
                        public boolean hasNext() {
                            return each.hasNext();
                        }

                        @Override
                        public K next() {
                            return each.next().getKey();
                        }

                        @Override
                        public void remove() {
                            each.remove();
                        }
                    };
                }

                @Override
                public int size() {
                    return entries.size();
                }

                @Override
                public boolean contains(Object key) {
                    return containsKey(key);
                }

                @Override
                public boolean remove(Object key) {
                    return Mapped.this.remove(key) != null;
                }
            };
        }

        /** A copy is a map of its own. */
        @Override
        public Object clone() {
            return new LinkedHashMap<>(this);
        }
    }
}
