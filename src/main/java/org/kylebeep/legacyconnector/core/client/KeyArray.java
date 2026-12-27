package org.kylebeep.legacyconnector.core.client;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The array behind {@code GameSettings.keyBindings} of 1.7.10 and 1.12.2. In the originals that is a plain field: the constructor puts the game's keys in,
 * {@code ClientRegistry.registerKeyBinding} puts a longer copy there, and a mod may write an element or the whole array. So a reader gets the same object until a key was
 * registered or a mod gave another array; writing one of the {@code keyBind...} fields leaves it alone, as there.
 */
public final class KeyArray<K> {
    private final IntSupplier count;
    private final Supplier<List<K>> registered;
    private K[] keys;
    private int taken;

    /** @param count how many keys mods registered so far (cheap: asked at every read), @param registered those keys in their order */
    public KeyArray(K[] game, IntSupplier count, Supplier<List<K>> registered) {
        this.keys = game;
        this.count = count;
        this.registered = registered;
    }

    public synchronized K[] get() {
        if (count.getAsInt() == taken) return keys;
        List<K> all = registered.get();
        for (K key : all.subList(Math.min(taken, all.size()), all.size())) {
            if (holds(key)) continue; // a mod put it there itself
            K[] longer = Arrays.copyOf(keys, keys.length + 1);
            longer[keys.length] = key;
            keys = longer;
        }
        taken = all.size();
        return keys;
    }

    /** A mod's own array, kept as it is; {@code register} is told each of its keys (most are known already). */
    public synchronized void set(K[] given, java.util.function.Consumer<K> register) {
        for (K key : given) if (key != null) register.accept(key);
        keys = given;
        taken = count.getAsInt();
    }

    private boolean holds(K key) {
        for (K one : keys) if (one == key) return true;
        return false;
    }
}
