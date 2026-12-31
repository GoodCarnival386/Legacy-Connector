package org.kylebeep.legacyconnector.core;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Who makes the old view of a game object when two threads ask for one at the same time (the server thread and a chunk thread, a loader of player data): both
 * make one, the first to be recorded counts, and the other thread takes that. What mods hang on a view would otherwise be on the one that was replaced.
 * No thread waits for another: a view's constructor runs mods' code.
 *
 * <p>A constructor may record the view itself ({@link #bind}) before it returns. {@code views} is the record, keyed by identity.</p>
 */
public final class FirstView<K, V> {
    private final Map<K, V> views;
    /** What this thread is making views of, with the view a constructor recorded meanwhile. */
    private final ThreadLocal<Map<K, V>> making = ThreadLocal.withInitial(IdentityHashMap::new);

    public FirstView(Map<K, V> views) {
        this.views = views;
    }

    /**
     * The view of {@code key} in {@code views} (a synchronized map), made when there is none. The map is not locked while it is made: a chest's view reads
     * the chest, which rolls its loot and may wait for a chunk, and the thread that generates that chunk asks the same map. Null when {@code make} has none.
     */
    public static <K, V> V of(Map<K, V> views, K key, Function<? super K, ? extends V> make) {
        V view = views.get(key);
        if (view != null) return view;
        V made = make.apply(key);
        if (made == null) return null;
        V first = views.putIfAbsent(key, made);
        return first != null ? first : made;
    }

    /** False when this thread is making the view of {@code key} already: it has none yet. */
    public boolean begin(K key) {
        var mine = making.get();
        if (mine.containsKey(key)) return false;
        mine.put(key, null);
        return true;
    }

    /** The constructor threw: whatever it recorded stays, as it does for any view. */
    public void failed(K key) {
        making.get().remove(key);
    }

    /** Records a view. While this thread is making the one of {@code key}, only if no other thread was faster; answers whether it is the one that counts. */
    public boolean bind(K key, V view) {
        var mine = making.get();
        if (!mine.containsKey(key)) {
            views.put(key, view);
            return true;
        }
        V bound = mine.put(key, view);
        V there = views.putIfAbsent(key, view);
        if (there == null || there == view) return true;
        // this constructor recorded another object before: the later one replaces it
        return bound != null && views.replace(key, bound, view);
    }

    /** Ends what {@link #begin} began. Answers the view that counts: {@code made}, or the one another thread recorded first. */
    public V settle(K key, V made) {
        V bound = making.get().remove(key);
        V there = views.putIfAbsent(key, made);
        if (there == null || there == made) return made;
        return bound != null && views.replace(key, bound, made) ? made : views.getOrDefault(key, there);
    }
}
