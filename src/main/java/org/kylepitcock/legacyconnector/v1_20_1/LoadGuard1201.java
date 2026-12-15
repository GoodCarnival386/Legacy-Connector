package org.kylepitcock.legacyconnector.v1_20_1;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.Event;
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
 * Handlers NeoForge registers itself ({@code @EventBusSubscriber} scanning, {@code DeferredRegister}), the mod constructor (the object is not initialised when
 * it throws, so the bytecode cannot return normally) and exceptions outside a mod-bus event stay with FML.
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
                listener.accept(event);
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

    private static boolean enabled() {
        return !Flags.NO_LOAD_CONTAINMENT.on();
    }

    @SuppressWarnings("unchecked")
    private static <E extends Throwable> void sneaky(Throwable t) throws E {
        throw (E) t;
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
        LegacyProblems.record(LegacyProblems.Kind.LOAD_FAILURE, modId, eventName, root.toString());
        if (first) {
            LOG.error("Mod {} threw in its {} handler; the failure is contained, the mod may be incomplete and is left out on the next launch", modId, eventName, t);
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
