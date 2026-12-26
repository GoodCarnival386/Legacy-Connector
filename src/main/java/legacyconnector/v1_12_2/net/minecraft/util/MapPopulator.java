package legacyconnector.v1_12_2.net.minecraft.util;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class MapPopulator {
    public static <K, V> Map<K, V> createMap(Iterable<K> keys, Iterable<V> values) {
        return populateMap(keys, values, new LinkedHashMap<>());
    }

    /** Puts each key with the value at its place; both must be as long as the other. */
    public static <K, V> Map<K, V> populateMap(Iterable<K> keys, Iterable<V> values, Map<K, V> map) {
        Iterator<V> it = values.iterator();
        for (K key : keys) map.put(key, it.next());
        if (it.hasNext()) throw new java.util.NoSuchElementException();
        return map;
    }
}
