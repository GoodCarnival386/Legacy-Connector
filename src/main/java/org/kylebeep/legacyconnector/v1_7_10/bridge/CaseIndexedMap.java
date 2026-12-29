package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Insertion-ordered map with a second, lower-cased index: legacy ids are case-insensitive ("IC2:blockOre"), and mods
 * look up thousands of names that do not exist (an integration for an absent mod) - a scan per miss is far too slow.
 */
final class CaseIndexedMap<V> extends LinkedHashMap<String, V> {
    private static final long serialVersionUID = 1L;
    private final transient Map<String, V> lower = new HashMap<>();
    private final transient Map<String, V> shared = new java.util.concurrent.ConcurrentHashMap<>();
    private transient volatile int changes;

    @Override
    public V put(String key, V value) {
        lower.putIfAbsent(key.toLowerCase(Locale.ROOT), value);
        V old = super.put(key, value);
        shared.put(key, value);
        changes++;
        return old;
    }

    @Override
    public V putIfAbsent(String key, V value) {
        V existing = super.putIfAbsent(key, value);
        if (existing == null) {
            lower.putIfAbsent(key.toLowerCase(Locale.ROOT), value);
            shared.put(key, value);
            changes++;
        }
        return existing;
    }

    @Override
    public V remove(Object key) {
        V old = super.remove(key);
        if (old != null && key instanceof String s) {
            lower.remove(s.toLowerCase(Locale.ROOT), old);
            shared.remove(s);
            changes++;
        }
        return old;
    }

    @Override
    public void clear() {
        super.clear();
        lower.clear();
        shared.clear();
        changes++;
    }

    /** The value of exactly this name, without the lock the map is changed under; null when there is none yet. */
    V published(String key) {
        return shared.get(key);
    }

    /** Moves on with every change; written under the lock. */
    int changes() {
        return changes;
    }

    V getIgnoreCase(String key) {
        return lower.get(key.toLowerCase(Locale.ROOT));
    }
}
