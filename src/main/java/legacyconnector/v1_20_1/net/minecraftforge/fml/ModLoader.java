package legacyconnector.v1_20_1.net.minecraftforge.fml;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Forge 1.20.1's {@code ModLoader}: a singleton ({@code ModLoader.get()}) with instance methods. NeoForge 1.21.1's class has static methods only, and its
 * events must be mod bus events; an event that is not one is not posted (nothing listens to it on a mod bus).
 */
public final class ModLoader {
    private static final ModLoader INSTANCE = new ModLoader();

    private ModLoader() {
    }

    public static ModLoader get() {
        return INSTANCE;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Event> void postEvent(T event) {
        if (event instanceof IModBusEvent) net.neoforged.fml.ModLoader.postEvent((Event & IModBusEvent) event);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Event> void postEventWrapContainerInModOrder(T event) {
        if (event instanceof IModBusEvent) net.neoforged.fml.ModLoader.postEventWrapContainerInModOrder((Event & IModBusEvent) event);
    }

    /**
     * {@code postEventWithWrapInModOrder(event, pre, post)}: each mod in order gets {@code pre}, then the event on its own bus, then {@code post} (Placebo
     * posts its registry events this way, setting the active container in {@code pre}). An event that is not a mod bus event is not posted.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Event> void postEventWithWrapInModOrder(T event, java.util.function.BiConsumer<net.neoforged.fml.ModContainer, T> pre,
            java.util.function.BiConsumer<net.neoforged.fml.ModContainer, T> post) {
        if (!(event instanceof IModBusEvent)) return;
        net.neoforged.fml.ModList.get().forEachModInOrder(container -> {
            pre.accept(container, event);
            container.acceptEvent((Event & IModBusEvent) event);
            post.accept(container, event);
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Event> T postEventWithReturn(T event) {
        if (event instanceof IModBusEvent) net.neoforged.fml.ModLoader.postEvent((Event & IModBusEvent) event);
        return event;
    }

    /**
     * {@code ModLoader.get().runEventGenerator(container -> event)}: one event per mod, built from that mod's container and sent to that mod's own bus
     * (Cracker's Wither Storm and CrackersLib gather per-mod registrations this way). An event that is not a mod bus event is not posted.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Event> void runEventGenerator(java.util.function.Function<net.neoforged.fml.ModContainer, T> generator) {
        for (net.neoforged.fml.ModContainer container : net.neoforged.fml.ModList.get().getSortedMods()) {
            T event = generator.apply(container);
            if (event instanceof IModBusEvent) container.acceptEvent((Event & IModBusEvent) event);
        }
    }

    public static boolean isDataGenRunning() {
        return net.neoforged.neoforge.data.loading.DatagenModLoader.isRunningDataGen();
    }

    /** Whether no loading error has happened so far. */
    public static boolean isLoadingStateValid() {
        return !net.neoforged.fml.ModLoader.hasErrors();
    }

    /** {@code ModLoader.get().addWarning(warning)}: listed on the loading warnings screen. */
    public void addWarning(ModLoadingWarning warning) {
        net.neoforged.fml.ModLoader.addLoadingIssue(warning.toIssue());
    }

    public boolean hasErrors() {
        return net.neoforged.fml.ModLoader.hasErrors();
    }

    /** Forge 1.20.1's loading states in the order they complete (the state names mods pass to {@link #hasCompletedState}). */
    static final java.util.List<String> STATES = java.util.List.of("CONSTRUCT", "CREATE_REGISTRIES", "OBJECT_HOLDERS", "INJECT_CAPABILITIES",
            "UNFREEZE_DATA", "LOAD_REGISTRIES", "CONFIG_LOAD", "COMMON_SETUP", "SIDED_SETUP", "ENQUEUE_IMC", "PROCESS_IMC", "COMPLETE", "FREEZE_DATA",
            "NETWORK_LOCK");

    /** How many of {@link #STATES} have completed, moved forward by the native lifecycle events ({@code Forge1201Runtime}). */
    private static volatile int completed;

    /** The layer's lifecycle listeners: every state up to and including {@code state} has completed. */
    public static void completed(String state) {
        int i = STATES.indexOf(state) + 1;
        if (i > completed) completed = i;
    }

    /**
     * {@code ModLoader.get().hasCompletedState("LOAD_REGISTRIES")} (Moonlight loads its configs at once when the registries are in, or queues them). An unknown
     * name answers false, as Forge's did.
     */
    public boolean hasCompletedState(String state) {
        int i = STATES.indexOf(state);
        return i >= 0 && i < completed;
    }
}
