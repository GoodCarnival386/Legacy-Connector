package org.kylebeep.legacyconnector.core.worldgen;

import java.util.AbstractCollection;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The structure starts of a 1.7.10 generator by chunk. 1.7.10 generated and spawned on one thread; here the starts are laid out on the generation threads
 * while the server thread asks which structure a mob stands in. Every access is guarded, and whoever goes over the starts goes over those there were when
 * it began (taking one out through the iterator still takes it out). It is a {@code HashMap}, as the field was in 1.2.5 to 1.6.4.
 */
public final class StartMap extends HashMap<Object, Object> {
    @Override
    public synchronized int size() {
        return super.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return super.isEmpty();
    }

    @Override
    public synchronized Object get(Object key) {
        return super.get(key);
    }

    @Override
    public synchronized Object getOrDefault(Object key, Object other) {
        return super.getOrDefault(key, other);
    }

    @Override
    public synchronized boolean containsKey(Object key) {
        return super.containsKey(key);
    }

    @Override
    public synchronized boolean containsValue(Object value) {
        return super.containsValue(value);
    }

    @Override
    public synchronized Object put(Object key, Object value) {
        return super.put(key, value);
    }

    @Override
    public synchronized Object putIfAbsent(Object key, Object value) {
        return super.putIfAbsent(key, value);
    }

    @Override
    public synchronized Object remove(Object key) {
        return super.remove(key);
    }

    @Override
    public synchronized boolean remove(Object key, Object value) {
        return super.remove(key, value);
    }

    @Override
    public synchronized void clear() {
        super.clear();
    }

    @Override
    public void putAll(Map<? extends Object, ? extends Object> other) {
        for (Map.Entry<? extends Object, ? extends Object> entry : other.entrySet()) put(entry.getKey(), entry.getValue());
    }

    @Override
    public void forEach(BiConsumer<? super Object, ? super Object> action) {
        for (Map.Entry<Object, Object> entry : now()) action.accept(entry.getKey(), entry.getValue());
    }

    @Override
    public Collection<Object> values() {
        return new AbstractCollection<>() {
            @Override
            public Iterator<Object> iterator() {
                return over(Map.Entry::getValue);
            }

            @Override
            public int size() {
                return StartMap.this.size();
            }
        };
    }

    @Override
    public Set<Object> keySet() {
        return new AbstractSet<>() {
            @Override
            public Iterator<Object> iterator() {
                return over(Map.Entry::getKey);
            }

            @Override
            public boolean contains(Object key) {
                return containsKey(key);
            }

            @Override
            public int size() {
                return StartMap.this.size();
            }
        };
    }

    @Override
    public Set<Map.Entry<Object, Object>> entrySet() {
        return new AbstractSet<>() {
            @Override
            public Iterator<Map.Entry<Object, Object>> iterator() {
                return over(entry -> entry);
            }

            @Override
            public int size() {
                return StartMap.this.size();
            }
        };
    }

    private synchronized List<Map.Entry<Object, Object>> now() {
        return new ArrayList<>(super.entrySet());
    }

    private <T> Iterator<T> over(Function<Map.Entry<Object, Object>, T> part) {
        Iterator<Map.Entry<Object, Object>> entries = now().iterator();
        return new Iterator<>() {
            private Map.Entry<Object, Object> last;

            @Override
            public boolean hasNext() {
                return entries.hasNext();
            }

            @Override
            public T next() {
                last = entries.next();
                return part.apply(last);
            }

            @Override
            public void remove() {
                if (last == null) throw new IllegalStateException();
                StartMap.this.remove(last.getKey());
                last = null;
            }
        };
    }
}
