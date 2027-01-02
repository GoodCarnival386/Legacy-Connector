package org.kylebeep.legacyconnector.v1_20_1;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.bus.api.IEventBus;

/**
 * The targets (a Class for its static handlers, an object for its instance handlers) registered on each event bus by a translated mod, whatever path did it:
 * the layer's {@code @EventBusSubscriber} injection ({@link AutoSubscribers1201}, which adds each mod-bus method behind the load guard), and the mod's own
 * {@code IEventBus.register} ({@code ForgeApi1201.busRegister} and its per-method fallbacks). Forge 1.20.1's {@code EventBus.register(target)} returned at
 * once for a target it already had, so a mod that registers its {@code @EventBusSubscriber} class by hand as well got each handler once; the paths here add
 * listeners one by one, which NeoForge's bus does not merge, so the handler would run twice. {@code unregister} frees the target again, as in Forge.
 *
 * <p>Forge's bus kept a list of listeners per registered object, handler methods and {@code addListener} consumers alike, and {@code unregister(object)}
 * took each of them off. The listeners the layer adds in place of the mod's own (one per method, a guarded or filtered consumer) are unknown to NeoForge's
 * bus under the mod's object, so they are noted here ({@link #added}) and taken off by {@link #release}.
 */
public final class Subscriptions1201 {
    private Subscriptions1201() {}

    private static final Map<Object, Set<Object>> BY_BUS = Collections.synchronizedMap(new IdentityHashMap<>());

    /** A listener standing in for a mod's object, and the bus it is on (a mod bus event's handler of a game bus object sits on the mod bus). */
    private record Added(IEventBus on, Object listener) {}

    /** By the bus the mod named and the object it named, both by identity. Guarded by itself. */
    private static final Map<Object, Map<Object, List<Added>>> LISTENERS = new IdentityHashMap<>();

    private static Set<Object> targets(Object bus) {
        return BY_BUS.computeIfAbsent(bus, b -> Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>())));
    }

    /** True the first time {@code target} is registered on {@code bus}; false when it already is (Forge's register returned without adding anything). */
    public static boolean claim(Object bus, Object target) {
        org.kylebeep.legacyconnector.core.degraded.Gaps.registered(target);
        return targets(bus).add(target);
    }

    /** Whether {@code target} is registered on {@code bus}. */
    public static boolean registered(Object bus, Object target) {
        Set<Object> s = BY_BUS.get(bus);
        return s != null && s.contains(target);
    }

    /** {@code listener} was put on {@code on} for the {@code target} a mod gave to {@code bus}. A null target cannot be unregistered: nothing to note. */
    public static void added(IEventBus bus, Object target, IEventBus on, Object listener) {
        if (target == null || target == listener && bus == on) return; // the bus knows the mod's own object
        synchronized (LISTENERS) {
            LISTENERS.computeIfAbsent(bus, b -> new IdentityHashMap<>()).computeIfAbsent(target, t -> new ArrayList<>()).add(new Added(on, listener));
        }
    }

    /** Takes the listeners noted for {@code target} off their buses; what the bus itself holds for the target is the caller's. */
    public static void detach(IEventBus bus, Object target) {
        List<Added> listeners;
        synchronized (LISTENERS) {
            Map<Object, List<Added>> byTarget = LISTENERS.get(bus);
            listeners = byTarget == null ? null : byTarget.remove(target);
        }
        if (listeners != null) for (Added a : listeners) a.on.unregister(a.listener);
        ScreenBackgrounds1201.closesNoMore(target);
    }

    /** {@code unregister(target)}: its listeners go, and the target may be registered again. */
    public static void release(IEventBus bus, Object target) {
        Set<Object> s = BY_BUS.get(bus);
        if (s != null) s.remove(target);
        detach(bus, target);
    }
}
