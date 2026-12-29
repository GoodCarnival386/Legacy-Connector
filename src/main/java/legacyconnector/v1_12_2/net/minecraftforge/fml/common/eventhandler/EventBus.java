package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

import java.lang.annotation.Annotation;
import org.kylebeep.legacyconnector.core.event.ReflectiveEventBus;

public class EventBus implements IEventExceptionHandler {
    private static final ReflectiveEventBus.Adapter ADAPTER = new ReflectiveEventBus.Adapter() {
        @Override
        public Class<? extends Annotation> subscribeAnnotation() {
            return SubscribeEvent.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Event.class;
        }

        @Override
        public int priority(Annotation subscribe) {
            return 4 - ((SubscribeEvent) subscribe).priority().ordinal();
        }

        @Override
        public boolean receiveCanceled(Annotation subscribe) {
            return ((SubscribeEvent) subscribe).receiveCanceled();
        }

        @Override
        public boolean isCanceled(Object event) {
            return ((Event) event).isCanceled();
        }

        @Override
        public Object currentOwnerToken() {
            return org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.active();
        }

        @Override
        public Object ownerOf(Class<?> listener) {
            var mod = org.kylebeep.legacyconnector.core.degraded.DegradedOwners.recordOf(listener);
            return mod != null && mod.platformData instanceof org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122 c ? c : null;
        }

        /**
         * As in Forge, a listener's mod becomes the active one only for events that ask for it ({@link IContextSetter}: the registry and model events of
         * the loading phase). In every other event the active mod stays what it is, during play none: the field is one for the whole game, and
         * the listeners of the render, server and worker threads would leave each other's mod in it.
         */
        @Override
        public Object enter(Object ownerToken, Class<?> eventType, Object event) {
            var owner = (org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122) ownerToken;
            if (event instanceof IContextSetter context && IContextSetter.class.isAssignableFrom(eventType)) {
                var previous = org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.active();
                org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.setActive(owner);
                context.setModContainer(owner);
                return new Context(context, previous);
            }
            return org.kylebeep.legacyconnector.v1_12_2.client.RenderShift1122.worldLast && org.kylebeep.legacyconnector.v1_12_2.client.ClientEvents1122.enterOwner(ownerToken)
                    ? SHIFTED : null;
        }

        @Override
        public void exit(Object saved) {
            if (saved == SHIFTED) {
                org.kylebeep.legacyconnector.v1_12_2.client.ClientEvents1122.exitOwner(true);
            } else if (saved instanceof Context context) {
                org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.setActive(context.previous());
                context.event().setModContainer(null); // the next listener may be the layer's own, of no mod
            }
        }
    };

    /** A handler run whose drawing was moved (see ClientEvents1122.enterOwner). */
    private record Shifted(Object previous) {}

    private static final Shifted SHIFTED = new Shifted(null);

    /** A handler run its mod is the active one for, and the mod active before. */
    private record Context(IContextSetter event, org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122 previous) {}

    private static final java.util.concurrent.ConcurrentHashMap<Integer, EventBus> BUSES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicInteger NEXT_ID = new java.util.concurrent.atomic.AtomicInteger();
    // Forge exposes these fields to coremods which install prebuilt IEventListeners.
    private final int busID = NEXT_ID.getAndIncrement();
    private final java.util.concurrent.ConcurrentHashMap<Object, java.util.ArrayList<IEventListener>> listeners = new java.util.concurrent.ConcurrentHashMap<>();
    final ReflectiveEventBus delegate;

    // Forge's fields: mods that post an event listener by listener read both
    private IEventExceptionHandler exceptionHandler = this;
    private boolean shutdown;

    static EventBus mcc$byId(int bus) {
        return BUSES.get(bus);
    }

    void mcc$clear() {
        listeners.clear();
        delegate.clear(null);
    }

    public EventBus() {
        this("legacy-1.12.2");
    }

    public EventBus(String name) {
        delegate = new ReflectiveEventBus(name, ADAPTER);
        delegate.onFailure(this::mcc$failed);
        BUSES.put(busID, this);
    }

    /** A bus whose listeners' failures go to {@code handler}, then to the poster. */
    public EventBus(IEventExceptionHandler handler) {
        this();
        exceptionHandler = java.util.Objects.requireNonNull(handler, "EventBus exception handler can not be null");
    }

    /**
     * A listener failed. A mod's own handler is told, and the failure thrown on, as in Forge. Forge did that on every bus, which ended the game;
     * on a bus without a handler of its own the layer writes the failure to the log and goes on with the next listener (one old mod must not
     * take the game down).
     */
    private void mcc$failed(Object event, java.util.List<ReflectiveEventBus.ListenerView> reached, int index, Throwable failure) {
        IEventExceptionHandler handler = exceptionHandler;
        if (handler == null || handler == this && !mcc$handlesFailures()) return;
        handler.handleException(this, (Event) event, ListenerList.mcc$listeners(reached), index, failure);
        com.google.common.base.Throwables.throwIfUnchecked(failure);
        throw new RuntimeException(failure);
    }

    /** Whether this is a mod's subclass with a {@link #handleException} of its own. */
    private boolean mcc$handlesFailures() {
        if (getClass() == EventBus.class) return false;
        try {
            return getClass().getMethod("handleException", EventBus.class, Event.class, IEventListener[].class, int.class, Throwable.class).getDeclaringClass() != EventBus.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** Forge's own handler: writes the failure and the listeners to the log. */
    @Override
    public void handleException(EventBus bus, Event event, IEventListener[] listeners, int index, Throwable throwable) {
        var log = legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog.log;
        log.error("Exception caught during firing event {}:", event, throwable);
        log.error("Index: {} Listeners:", index);
        for (int i = 0; i < listeners.length; i++) log.error("{}: {}", i, listeners[i]);
    }

    /** Ends the bus: later events reach nobody. */
    public void shutdown() {
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog.log.warn("EventBus {} shutting down - future events will not be posted.", busID);
        shutdown = true;
    }

    public void register(Object target) {
        delegate.register(target);
    }

    public void unregister(Object target) {
        var direct = listeners.remove(target);
        if (direct != null) direct.forEach(delegate::unregister);
        delegate.unregister(target);
    }

    /** @return true if the event was canceled */
    public boolean post(Event event) {
        if (shutdown) return false;
        if (event instanceof org.kylebeep.legacyconnector.v1_12_2.bridge.CrossEvent1122 carried) return carried.postHome(); // another version's event: its listeners are on its own bus
        return delegate.post(event);
    }

    /** Bridge helper: a server or world tick; a handler whose mod is generating a chunk at the moment runs a little later. */
    public void mcc$postTick(Event event) {
        delegate.postTick(event);
    }

    /** Bridge helper: runs the action once a listener of the event type exists. */
    public void mcc$whenListened(Class<? extends Event> type, Runnable action) {
        delegate.whenListened(type, action);
    }

    /** Bridge helper: avoids building legacy event objects nobody listens to. */
    public boolean mcc$hasListeners(Class<? extends Event> type) {
        return delegate.hasListeners(type);
    }
}
