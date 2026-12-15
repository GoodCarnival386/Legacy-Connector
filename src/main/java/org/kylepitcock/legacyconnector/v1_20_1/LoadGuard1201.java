package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.kylepitcock.legacyconnector.core.Quarantine;
import org.kylepitcock.legacyconnector.core.flags.Flags;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Containment of load-phase failures of one translated 1.20.1 mod. A listener a mod put on its mod bus (setup, registration, config, IMC and load complete
 * events) that throws while the game is still loading would make FML stop the whole start with a loading error. The guard catches it, attributes it to the
 * mod that registered the listener, records the event and exception ({@link LegacyProblems} {@code load_failure}, the log, the quarantine list so the
 * next launch leaves the mod out) and lets the other mods continue.
 *
 * <p>Limits: only listeners that go through {@code ForgeApi1201.addListenerSafe}, {@code busRegister}'s per-method path and {@code subscribeStatics} are guarded.
 * The mod constructor is guarded twice ({@link #containConstruction}): FML constructs a loader-generated entry class that builds the main class inside a
 * handler (a main class that cannot be linked, a failure in the arguments of its {@code super(...)} call), and the body of the constructor has a handler of
 * its own. FML's registration of the mod's {@code @EventBusSubscriber} classes and exceptions outside a mod-bus event stay with FML.
 */
public final class LoadGuard1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/LoadGuard");
    private static final Map<String, String> FAILED = new ConcurrentHashMap<>();
    private static volatile boolean loadingDone;

    private LoadGuard1201() {}

    /** The mod being constructed, or null when no (or a native) mod is active. */
    public static String activeMod() {
        try {
            ModContainer c = ModLoadingContext.get().getActiveContainer();
            return c == null ? null : c.getModId();
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static void loadingDone() {
        loadingDone = true;
    }

    public static int failedCount() {
        return FAILED.size();
    }

    public static Map<String, String> failed() {
        return Map.copyOf(FAILED);
    }

    /** Wraps a listener registered by {@code modId}; the original when the mod is not a translated one. */
    public static <T extends Event> Consumer<T> guard(String modId, Consumer<T> listener) {
        if (modId == null || !Forge1201Runtime.modIds().contains(modId)) return listener;
        // translated handlers see blocks registered before mob effects, as on Forge 1.20.1; outside the containment, so a held event that throws
        // later is still put on this mod
        return RegisterOrder1201.ordered(legacyListener(modId, listener, enabled()));
    }

    static <T extends Event> Consumer<T> legacyListener(String modId, Consumer<T> listener, boolean containLoadFailures) {
        return event -> {
            // Forge 1.20.1 never emitted equipment changes for the new BODY slot.
            if (event instanceof LivingEquipmentChangeEvent change && !legacyEquipmentSlot(change.getSlot())) return;
            try {
                if (event instanceof net.neoforged.neoforge.event.LootTableLoadEvent loot) {
                    // which mod's handler leaves a null pool entry (dropped later by LootNullEntries1201, the loss goes to this mod)
                    int before = org.kylepitcock.legacyconnector.v1_20_1.migrate.LootNullEntries1201.nullCount(loot.getTable());
                    listener.accept(event);
                    if (org.kylepitcock.legacyconnector.v1_20_1.migrate.LootNullEntries1201.nullCount(loot.getTable()) > before) {
                        org.kylepitcock.legacyconnector.v1_20_1.migrate.LootNullEntries1201.noteAdder(loot.getName(), modId);
                    }
                } else {
                    listener.accept(event);
                }
            } catch (VirtualMachineError e) {
                throw e;
            } catch (Throwable t) {
                if (!containLoadFailures || loadingDone || !(event instanceof IModBusEvent)) sneaky(t);
                fail(modId, event.getClass().getSimpleName(), t);
            }
        };
    }

    private static boolean legacyEquipmentSlot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND, OFFHAND, FEET, LEGS, CHEST, HEAD -> true;
            default -> false;
        };
    }

    /**
     * Called by the catch block the loader wraps around a mod's mod-bus handler: swallows the exception when it belongs to a translated mod that is
     * still loading, rethrows it otherwise.
     */
    public static void contain(Object event, Throwable t) {
        String mod = activeMod();
        if (t instanceof VirtualMachineError || loadingDone || !enabled() || mod == null || !Forge1201Runtime.modIds().contains(mod)) {
            sneaky(t);
            return;
        }
        fail(mod, event == null ? "?" : event.getClass().getSimpleName(), t);
    }

    /**
     * A translated mod's {@code @Mod} constructor threw (the loader wraps its body, after the {@code super(...)} call): put on that mod, so FML does not
     * stop the start and refuse every later event to every mod. A native mod, a failure after loading or with containment off is thrown again.
     */
    public static void containConstruction(String mod, Throwable t) {
        if (t instanceof VirtualMachineError || loadingDone || !enabled() || mod == null || !Forge1201Runtime.modIds().contains(mod)) {
            sneaky(t);
            return;
        }
        fail(mod, "construction", t);
    }

    /**
     * NeoForge's {@code ModLoader.postEventWrapContainerInModOrder} for the registry events: each mod in order, as the active container. A handler of a
     * translated mod that throws there (its {@code DeferredRegister}, a scanned subscriber: the handlers the other guards do not reach) would stop the
     * event for every mod after it, and the game then rolls every registry back to vanilla. While the game loads, such a failure is put on its mod (log,
     * problems, quarantine) and the next mod still gets the event; a failure of any other mod stops the start as before.
     * <p>Like NeoForge (and Forge 1.20.1), the event goes out one priority phase at a time across all mods: every mod's HIGHEST listeners, then every
     * mod's HIGH listeners, and so on. A LOWEST listener of one mod (Registrate's {@code onRegisterLate}) must see the NORMAL registrations of every
     * other mod; posting each mod's whole bus in turn broke that (native mods found other mods' blocks unbound when their items registered). A mod that
     * failed in one phase gets no later phase of the same event.
     */
    public static void postInModOrder(Event event) {
        if (!(event instanceof IModBusEvent)) return;
        ModLoadingContext context = ModLoadingContext.get();
        java.util.Set<String> failed = new java.util.HashSet<>();
        for (EventPriority phase : EventPriority.values()) {
            net.neoforged.fml.ModList.get().forEachModInOrder(container -> {
                if (failed.contains(container.getModId())) return;
                context.setActiveContainer(container);
                try {
                    container.acceptEvent(phase, (Event & IModBusEvent) event);
                } catch (RuntimeException | LinkageError t) {
                    String mod = container.getModId();
                    if (loadingDone || !enabled() || !Forge1201Runtime.modIds().contains(mod)) throw t;
                    failed.add(mod);
                    fail(mod, event.getClass().getSimpleName(), t);
                } finally {
                    context.setActiveContainer(null);
                }
            });
        }
    }

    /**
     * Forge 1.20.1's {@code ModLoader.postEventWithWrapInModOrder(event, pre, post)}: each mod in order, {@code pre} and {@code post} around its bus (the
     * caller sets the active container there). A translated mod that throws while the game loads (in its handler or in the caller's {@code pre}/{@code post})
     * has the failure put on it and the next mod still gets the event; a failure of any other mod, or after loading, propagates as on Forge.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <E extends Event> void postInModOrder(E event, java.util.function.BiConsumer<ModContainer, E> pre, java.util.function.BiConsumer<ModContainer, E> post) {
        if (!(event instanceof IModBusEvent)) return;
        java.util.Set<String> failed = new java.util.HashSet<>();
        for (EventPriority phase : EventPriority.values()) {
            net.neoforged.fml.ModList.get().forEachModInOrder(container -> {
                if (failed.contains(container.getModId())) return;
                boolean inPost = false;
                try {
                    if (pre != null) pre.accept(container, event);
                    container.acceptEvent(phase, (Event & IModBusEvent) event);
                    inPost = true;
                    if (post != null) post.accept(container, event);
                } catch (RuntimeException | LinkageError t) {
                    String mod = container.getModId();
                    if (loadingDone || !enabled() || !Forge1201Runtime.modIds().contains(mod)) throw t;
                    failed.add(mod);
                    fail(mod, event.getClass().getSimpleName(), t);
                    if (post != null && !inPost) {
                        try {
                            post.accept(container, event);
                        } catch (RuntimeException | LinkageError ignored) {
                            // the failure is already on this mod
                        }
                    }
                }
            });
        }
    }

    /**
     * Forge's {@code ModLoader.get().postEvent(event)} of a translated mod (a library posting its own mod bus event to every mod, often from inside its
     * own handler): each mod in order, like NeoForge's {@code ModLoader.postEvent}, but a listener of a translated mod that throws while the game loads
     * is put on that mod and the next mod still gets the event; before, the failure travelled back through the poster and stopped the start. The
     * active mod is left as it is (the poster's). Returns false when containment does not apply; the caller then posts as NeoForge does.
     */
    public static boolean postToEachMod(Event event) {
        if (!(event instanceof IModBusEvent) || !containsRegisterEvents()) return false;
        java.util.Set<String> failed = new java.util.HashSet<>();
        for (EventPriority phase : EventPriority.values()) {
            net.neoforged.fml.ModList.get().forEachModInOrder(container -> {
                if (failed.contains(container.getModId())) return;
                try {
                    container.acceptEvent(phase, (Event & IModBusEvent) event);
                } catch (RuntimeException | LinkageError t) {
                    String mod = container.getModId();
                    if (!Forge1201Runtime.modIds().contains(mod)) throw t;
                    failed.add(mod);
                    fail(mod, event.getClass().getSimpleName(), t);
                }
            });
        }
        return true;
    }

    /** Whether {@link #postInModOrder} replaces NeoForge's loop: translated mods are hosted and containment is on. */
    public static boolean containsRegisterEvents() {
        return enabled() && !loadingDone && !Forge1201Runtime.modIds().isEmpty();
    }

    private static boolean enabled() {
        return !Flags.NO_LOAD_CONTAINMENT.on();
    }

    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void sneaky(Throwable t) throws E {
        throw (E) t;
    }

    /** Whether deferred work ({@code enqueueWork}) of this mod is guarded: a translated mod, containment on, the game still loading. */
    public static boolean guardsWork(String mod) {
        return mod != null && enabled() && !loadingDone && Forge1201Runtime.modIds().contains(mod);
    }

    /** Deferred work of a translated mod threw while the game loads: put on that mod (see {@link #guardsWork}); otherwise rethrown. */
    public static void containWork(String mod, Throwable t) {
        if (!guardsWork(mod)) sneaky(t);
        fail(mod, "deferred setup", t);
    }

    /**
     * A failure the layer contained itself while posting a legacy event to one hosted mod (no loader-made catch around that handler): recorded and
     * quarantined like a contained one. Not for mods the layer does not host, nor after loading.
     */
    public static boolean recordContained(String modId, String eventName, Throwable t) {
        if (t instanceof VirtualMachineError || loadingDone || !enabled() || modId == null || !Forge1201Runtime.modIds().contains(modId)) return false;
        fail(modId, eventName, t);
        return true;
    }

    /**
     * Whether the class comes from a hosted mod whose loading failed and was contained: objects it built and never registered are left over from
     * the failure.
     */
    public static boolean ofFailedMod(Class<?> c) {
        if (FAILED.isEmpty() || c == null) return false;
        String module = c.getModule().getName();
        if (module == null) return false;
        for (String id : FAILED.keySet()) {
            var container = net.neoforged.fml.ModList.get().getModContainerById(id).orElse(null);
            if (container != null && module.equals(container.getModInfo().getOwningFile().moduleName())) return true;
        }
        return false;
    }

    static void fail(String modId, String eventName, Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        String reason = (eventName + ": " + root.getClass().getSimpleName() + (root.getMessage() == null ? "" : ": " + root.getMessage())).replaceAll("\\s+", " ").trim();
        if (reason.length() > 200) reason = reason.substring(0, 200) + "...";
        boolean first = FAILED.putIfAbsent(modId, reason) == null;
        String version = Forge1201Runtime.sourceVersion(modId);
        if (!org.kylepitcock.legacyconnector.v1_20_1.migrate.FailureAttribution1201.isLinkFailure(t)) {
            // an exception in the mod's own code (not a missing API): contained, the mod is kept (it may come from another mod or from the layer)
            LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, modId, eventName, root.toString());
            if (first) LOG.error("Legacy {} mod {} threw in its {} handler; the failure is contained and the mod may be incomplete. It is not a missing API, "
                    + "so the mod is kept; if it repeats, report it with latest.log", version, modId, eventName, t);
            else LOG.error("Legacy {} mod {} threw again in its {} handler: {}", version, modId, eventName, root.toString());
            return;
        }
        LegacyProblems.record(LegacyProblems.Kind.LOAD_FAILURE, modId, eventName, root.toString());
        if (first) {
            LOG.error("Legacy {} mod {} cannot run here ({} in its {} handler); the failure is contained, the mod may be incomplete and is left out on the next launch",
                    version, modId, root.getClass().getSimpleName(), eventName, t);
            try {
                Quarantine.recordNow(modId, reason);
            } catch (RuntimeException e) {
                LOG.warn("Could not quarantine {}: {}", modId, e.toString());
            }
        } else {
            LOG.error("Mod {} threw again in its {} handler: {}", modId, eventName, root.toString());
        }
    }
}
