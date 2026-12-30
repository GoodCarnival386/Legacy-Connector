package org.kylebeep.legacyconnector.core.registry;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * An identity map of a bridge, changed and walked under the bridge's lock as before; {@link #published} answers without it. World generation threads,
 * the server and the game's window ask for the name or item of a block all the time, and each waited for whoever held the lock.
 */
public final class SharedIdentityMap<K, V> extends IdentityHashMap<K, V> {
    private static final long serialVersionUID = 1L;
    private static final VarHandle SLOT = MethodHandles.arrayElementVarHandle(Object[].class);
    /** Key, value, key, value...; never more than half full, so a search ends at an empty place. */
    private transient volatile Object[] table = new Object[64];
    private transient int used;

    /** The value of {@code key}, or null; while another thread changes it, the answer from before or after the change. */
    @SuppressWarnings("unchecked")
    public V published(Object key) {
        if (key == null) return null;
        Object[] t = table;
        for (int i = place(key, t.length); ; i = i + 2 & t.length - 1) {
            Object k = SLOT.getAcquire(t, i);
            if (k == null) return null;
            if (k == key) return (V) SLOT.getAcquire(t, i + 1);
        }
    }

    private static int place(Object key, int length) {
        int h = System.identityHashCode(key);
        return (h ^ h >>> 16) << 1 & length - 1;
    }

    private void publish(Object[] t, Object key, Object value) {
        int i = place(key, t.length);
        for (Object k; (k = t[i]) != null; i = i + 2 & t.length - 1) {
            if (k == key) {
                SLOT.setRelease(t, i + 1, value);
                return;
            }
        }
        SLOT.setRelease(t, i + 1, value); // the value first: who finds the key finds it
        SLOT.setRelease(t, i, key);
        used++;
    }

    private void rebuild(int length) {
        Object[] t = new Object[length];
        used = 0;
        for (Map.Entry<K, V> e : entrySet()) if (e.getKey() != null) publish(t, e.getKey(), e.getValue());
        table = t;
    }

    @Override
    public V put(K key, V value) {
        V old = super.put(key, value);
        if (key == null) return old;
        if ((used + 1) * 4 > table.length) rebuild(table.length * 2);
        else publish(table, key, value);
        return old;
    }

    @Override
    public V remove(Object key) {
        boolean had = containsKey(key);
        V old = super.remove(key);
        if (had) rebuild(table.length);
        return old;
    }

    @Override
    public void clear() {
        super.clear();
        rebuild(64);
    }
}
