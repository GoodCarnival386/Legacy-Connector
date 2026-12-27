package org.kylebeep.legacyconnector.v1_20_1;

import com.google.common.collect.MapMaker;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.core.degraded.DegradedOwners;
import org.kylebeep.legacyconnector.v1_18_2.migrate.NeverPosted1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ModOwners1201;

/**
 * The runtime side of the audit finding {@code event-never-posted} for 1.13.2 to 1.20.1 mods: handlers of an old Forge event that only the layer can post
 * (its class is one of the layer's own), and that did not come while the game ran. NeoForge's and the mods' own events are left alone: whether those come is
 * not the layer's doing. One listener per bus and event class notes the first time it is posted; {@code legacyconnector-degraded.txt} lists the rest: an event
 * no class of the layer makes under {@link Degraded.Category#EVENT_NEVER_POSTED}, the heading the 1.7.10 and 1.12.2 buses use, one the layer does post but
 * that did not happen (no player came, nobody was hurt) under {@link Degraded.Category#EVENT_NOT_SEEN}. An object registered on both buses, as MCreator's
 * mods do, is served by either.
 */
public final class EventCensus1201 {
    /** The handlers of one registered object: its mod and how many. */
    private record Handlers(String mod, long count) {}

    /** One line of the report. */
    private record Row(Degraded.Category category, String mod, String event) {}

    private static final class Watched {
        /** By registered object, by identity and weak: the bus holds what is registered, and what a mod took off again is not kept alive by this list. */
        final Map<Object, Handlers> handlers = new MapMaker().weakKeys().makeMap();
        /** Listeners without an object, per mod. */
        final Map<String, Long> unnamed = new HashMap<>();
        volatile boolean posted;
    }

    private static final Map<IEventBus, Map<Class<?>, Watched>> BUSES = new IdentityHashMap<>();
    private static Set<Row> listed = new HashSet<>();
    /** The shim classes the layer makes objects of (internal names, from the liveness file of the build); empty: not known. */
    private static Set<String> built;

    static {
        Degraded.addFlushHook(EventCensus1201::list);
    }

    private EventCensus1201() {}

    /** An event class of the layer: the old Forge events that NeoForge has no class for. */
    static boolean ours(Class<?> type) {
        String n = type.getName();
        return n.startsWith("legacyconnector.") || n.startsWith("org.kylebeep.legacyconnector.");
    }

    /** A handler was added. {@code owner}: the mod's object or class, or null (the mod that is loading). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void subscribed(IEventBus bus, Class<? extends Event> type, Object owner) {
        if (!ours(type)) return;
        Watched watched;
        boolean first;
        synchronized (BUSES) {
            Map<Class<?>, Watched> types = BUSES.computeIfAbsent(bus, b -> new HashMap<>());
            first = !types.containsKey(type);
            watched = types.computeIfAbsent(type, t -> new Watched());
            if (owner == null) watched.unnamed.merge(mod(null), 1L, Long::sum);
            else watched.handlers.merge(owner, new Handlers(mod(owner), 1), (a, b) -> new Handlers(a.mod, a.count + 1));
        }
        if (!first) return;
        Consumer<Event> seen = e -> watched.posted = true;
        bus.addListener(EventPriority.HIGHEST, true, (Class) type, (Consumer) seen);
    }

    private static String mod(Object owner) {
        Class<?> c = owner == null ? null : owner instanceof Class<?> k ? k : owner.getClass();
        String mod = c == null ? LoadGuard1201.activeMod() : ModOwners1201.of(c);
        return mod != null ? mod : DegradedOwners.of(c);
    }

    /** Forgets every handler; {@code names}: the shim classes the layer makes, null for the build's own list. */
    static void resetForTests(Set<String> names) {
        synchronized (BUSES) {
            BUSES.clear();
            listed = new HashSet<>();
            built = names;
        }
    }

    private static Set<String> built() {
        if (built != null) return built;
        Set<String> names = new HashSet<>();
        try (InputStream in = EventCensus1201.class.getClassLoader().getResourceAsStream("legacyconnector/shim-liveness.txt")) {
            if (in != null) {
                BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = lines.readLine()) != null; ) if (l.startsWith("B - ")) names.add(l.substring(4));
            }
        } catch (IOException e) {
            names.clear();
        }
        if (names.isEmpty()) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Events").warn("The list of the events the layer makes (legacyconnector/shim-liveness.txt) is missing or "
                    + "unreadable: the report cannot tell old events the layer never posts from those that did not come");
        }
        return built = names;
    }

    /** Whether nothing in the layer makes such an event. What is not known for sure (no list, a base class, a class outside the shim) is not claimed. */
    private static boolean neverMade(Class<?> type) {
        if (NeverPosted1182.class.isAssignableFrom(type)) return true;
        String name = type.getName().replace('.', '/');
        if (!name.startsWith("legacyconnector/") || Modifier.isAbstract(type.getModifiers()) || built().isEmpty()) return false;
        return !built().contains(name) && built().stream().noneMatch(b -> b.startsWith(name + "$"));
    }

    /** Before the ledger is written: the handlers of the events that have not come yet; an event that came since the last time is taken off. */
    private static void list() {
        Map<Row, Long> now = new HashMap<>();
        Set<Row> gone;
        synchronized (BUSES) {
            Map<Class<?>, Set<Object>> served = new HashMap<>();
            for (Map<Class<?>, Watched> types : BUSES.values()) {
                types.forEach((type, w) -> {
                    if (!w.posted) return;
                    Set<Object> owners = served.computeIfAbsent(type, t -> Collections.newSetFromMap(new IdentityHashMap<>()));
                    owners.addAll(w.handlers.keySet());
                });
            }
            for (Map<Class<?>, Watched> types : BUSES.values()) {
                types.forEach((type, w) -> {
                    if (w.posted) return;
                    Set<Object> elsewhere = served.getOrDefault(type, Set.of());
                    Degraded.Category category = neverMade(type) ? Degraded.Category.EVENT_NEVER_POSTED : Degraded.Category.EVENT_NOT_SEEN;
                    w.unnamed.forEach((mod, n) -> now.merge(new Row(category, mod, type.getName()), n, Long::sum));
                    w.handlers.forEach((owner, h) -> {
                        if (!elsewhere.contains(owner)) now.merge(new Row(category, h.mod, type.getName()), h.count, Long::sum);
                    });
                });
            }
            gone = new HashSet<>(listed);
            gone.removeAll(now.keySet());
            listed = new HashSet<>(now.keySet());
        }
        for (Row old : gone) Degraded.set(old.category, old.mod, old.event, 0, () -> "");
        now.forEach((row, n) -> Degraded.set(row.category, row.mod, row.event, n, () -> row.category == Degraded.Category.EVENT_NEVER_POSTED
                ? "handlers (the count) of an old Forge event nothing in the layer makes"
                : "handlers (the count) of an old Forge event that comes when its cause happens, which it did not while the game ran"));
    }
}
