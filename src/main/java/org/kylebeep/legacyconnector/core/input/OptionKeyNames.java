package org.kylebeep.legacyconnector.core.input;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The name each key has in options.txt. The game saves a key by its name and never asks whether two have the same one, which happens as soon as an old
 * version of a mod runs beside the native one (Carbon Config, #151). Then
 * <ul>
 * <li>options.txt gets two lines of one name, and FML's early window, which collects the lines into a map, stops every later start before any mod is
 * loaded;</li>
 * <li>the game's table of all keys, kept by name, holds only the one made last: the other never hears a key press.</li>
 * </ul>
 * One of them keeps the name, the native mod's if there is one, so its saved key stays. The others are saved, and listed in the table, as "name.2",
 * "name.3"... {@link KeyMapping#getName} is not touched: it is also the text the controls screen translates.
 */
public final class OptionKeyNames {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Keys");
    /** The keys of hosted mods. A key does not define equals: this is by identity. */
    private static final Set<KeyMapping> HOSTED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** A hosted mod's listener for the key registration runs on this thread. */
    private static final ThreadLocal<Boolean> REGISTERING = new ThreadLocal<>();
    /** The keys that are not saved under their own name; nearly always none. */
    private static volatile Map<KeyMapping, String> renamed = Map.of();

    private OptionKeyNames() {}

    /** A key of a hosted mod: it gives way to a native mod's key of the same name. */
    public static KeyMapping hosted(KeyMapping key) {
        HOSTED.add(key);
        return key;
    }

    /** Runs a hosted mod's listener of the key registration event. */
    public static void registering(Runnable listener) {
        REGISTERING.set(true);
        try {
            listener.run();
        } finally {
            REGISTERING.remove();
        }
    }

    /** A key is handed to the registration event. */
    public static void registered(KeyMapping key) {
        if (key != null && REGISTERING.get() != null) hosted(key);
    }

    /** The name {@code key} is saved under. */
    public static String saved(KeyMapping key, String name) {
        String other = renamed.get(key);
        return other == null ? name : other;
    }

    /** Gives every key a name of its own, in options.txt and in the game's table. Returns the keys, each of them once. */
    public static KeyMapping[] arrange(KeyMapping[] keys) {
        List<KeyMapping> once = once(List.of(keys));
        Map<String, KeyMapping> table = table();
        Map<KeyMapping, String> names = names(once, KeyMapping::getName, HOSTED::contains, (name, key) -> {
            KeyMapping there = table.get(name);
            return there != null && there != key;
        });
        if (!names.isEmpty()) {
            Set<String> shared = new HashSet<>();
            names.forEach((key, name) -> {
                shared.add(key.getName());
                if (!name.equals(renamed.get(key)))
                    LOG.info("Two keys are named '{}': the one in '{}' is saved as '{}' in options.txt", key.getName(), key.getCategory(), name);
            });
            for (KeyMapping key : once) if (shared.contains(key.getName())) table.put(names.getOrDefault(key, key.getName()), key);
        }
        renamed = names;
        return once.size() == keys.length ? keys : once.toArray(new KeyMapping[0]);
    }

    /** After a key was added to the options: as {@link #arrange}, before {@code KeyMapping.resetMapping()}. */
    public static void arrange(Options options) {
        options.keyMappings = arrange(options.keyMappings);
    }

    static <K> List<K> once(Collection<K> keys) {
        Set<K> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        List<K> out = new ArrayList<>();
        for (K key : keys) if (seen.add(key)) out.add(key);
        return out;
    }

    /**
     * The keys that cannot have their own name, with the one they get. Of those that share a name the first that is not {@code hosted} keeps it, else the
     * first. {@code used}: a name that belongs to some other key already.
     */
    static <K> Map<K, String> names(List<K> keys, Function<K, String> name, Predicate<K> hosted, BiPredicate<String, K> used) {
        Map<String, Set<K>> byName = new HashMap<>();
        for (K key : keys) byName.computeIfAbsent(name.apply(key), n -> new LinkedHashSet<>()).add(key);
        if (byName.size() == keys.size()) return Map.of();
        Map<K, String> out = new IdentityHashMap<>();
        Set<String> given = new HashSet<>();
        Set<String> done = new HashSet<>();
        for (K any : keys) { // in the order of the keys: the same names at every start
            String shared = name.apply(any);
            if (!done.add(shared)) continue;
            Set<K> same = byName.get(shared);
            if (same.size() == 1) continue;
            K keeps = same.stream().filter(hosted.negate()).findFirst().orElse(same.iterator().next());
            int number = 2;
            for (K key : same) {
                if (key == keeps) continue;
                String other = shared + "." + number++;
                while (byName.containsKey(other) || used.test(other, key) || !given.add(other)) other = shared + "." + number++;
                out.put(key, other);
            }
        }
        return out;
    }

    private static Map<String, KeyMapping> table;

    @SuppressWarnings("unchecked")
    private static synchronized Map<String, KeyMapping> table() {
        if (table != null) return table;
        try {
            Field all = KeyMapping.class.getDeclaredField("ALL");
            all.setAccessible(true);
            return table = (Map<String, KeyMapping>) all.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("The game's table of keys cannot be read ({}): of two keys with one name only the last one made reacts", e.toString());
            return table = new HashMap<>();
        }
    }
}
