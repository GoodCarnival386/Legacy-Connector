package org.kylebeep.legacyconnector.v1_20_1;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;

/**
 * The order of the listeners that register entity renderers and model layers, as Forge had it up to 1.20.1: the mod loader handed an event to one mod
 * after the other, and a listener's priority counted among the listeners of its mod only. NeoForge asks all mods for their {@code HIGHEST} listeners
 * first, then for {@code HIGH} and so on. The last registration of a layer or renderer wins, so an addon that replaces another mod's layer with a raised
 * priority lost to the mod it is loaded after.
 *
 * <p>Only these events: for the others NeoForge's order is wanted (a mod's {@code LOWEST} registrations after all other mods' normal ones,
 * {@code LoadGuardPhaseOrder1201Test}).
 *
 * <p>All listeners of a bus for one event are one listener of normal priority here, which calls them by their priorities; within one, in the order they came.
 */
public final class ModBusOrder1201 {
    private record Entry(EventPriority priority, boolean receiveCanceled, Consumer<Event> listener) {}

    private static final String RENDERERS = "net.neoforged.neoforge.client.event.EntityRenderersEvent";

    /** The entries by bus and event class; a bus lives as long as its mod. */
    private static final Map<IEventBus, Map<Class<?>, List<Entry>>> LISTENERS = Collections.synchronizedMap(new IdentityHashMap<>());

    private ModBusOrder1201() {}

    /** Adds the listener when the type is one of these events; false for any other event. The bus refuses a listener as it would without this. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean add(IEventBus bus, EventPriority priority, boolean receiveCanceled, Class<? extends Event> type, Consumer<?> listener) {
        if (!lastWins(type)) return false;
        synchronized (LISTENERS) {
            Map<Class<?>, List<Entry>> ofBus = LISTENERS.computeIfAbsent(bus, b -> new HashMap<>());
            List<Entry> old = ofBus.get(type);
            if (old == null) bus.addListener(EventPriority.NORMAL, true, (Class) type, (Consumer) event -> post(bus, type, (Event) event));
            List<Entry> now = old == null ? new ArrayList<>() : new ArrayList<>(old);
            int at = now.size();
            while (at > 0 && now.get(at - 1).priority().compareTo(priority) > 0) at--;
            now.add(at, new Entry(priority, receiveCanceled, (Consumer<Event>) listener));
            ofBus.put(type, now);
        }
        return true;
    }

    /** {@code EntityRenderersEvent} and its kinds; by name, the class is the client's. */
    static boolean lastWins(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) if (c.getName().equals(RENDERERS)) return true;
        return false;
    }

    private static void post(IEventBus bus, Class<?> type, Event event) {
        List<Entry> entries;
        synchronized (LISTENERS) {
            entries = LISTENERS.get(bus).get(type); // never changed, only replaced
        }
        for (Entry e : entries) {
            if (e.receiveCanceled() || !(event instanceof ICancellableEvent c) || !c.isCanceled()) e.listener().accept(event);
        }
    }
}
