package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;
import org.kylebeep.legacyconnector.core.degraded.Ledgers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What the layer does for all legacy mods together, between their own loading phases: registering what they left unregistered, their creative tabs, fluids,
 * mobs, world types. All of it runs inside one registry event and calls the mods' code, so an exception that left it would end the start of the game for
 * every mod. One mod's error costs that mod the thing it broke on, with a message that names both ({@link #each}); an error nobody can be named for costs
 * the one step, never the steps after it ({@link #step}).
 */
public final class LoadSteps {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    private LoadSteps() {}

    /** A step that may throw what it likes. */
    @FunctionalInterface
    public interface Step {
        void run() throws Exception;
    }

    /** Runs the step; returns whether it came to its end. {@code version} is the legacy version it belongs to, null for all of them. */
    public static boolean step(String version, String what, Step step) {
        try {
            step.run();
            return true;
        } catch (Throwable t) {
            fatal(t);
            String mod = Ledgers.ownerOfThrowable(t);
            LOG.error("{}{} stopped at an error{}; loading goes on without the rest of this step", version == null ? "" : version + ": ", what,
                    mod.startsWith("(") ? "" : " in the code of " + mod, t);
            LegacyLifecycle.stepCutShort(version);
            return false;
        }
    }

    /** Runs {@code one} for each thing; one that fails is left out and its mod named. {@code owner} gives the mod's id, or an object or class of the mod. */
    public static <T> void each(Collection<? extends T> all, String what, Function<? super T, ?> owner, Consumer<? super T> one) {
        for (T thing : new ArrayList<>(all)) {
            try {
                one.accept(thing);
            } catch (Throwable t) {
                fatal(t);
                String mod = owner(thing, owner, t);
                LOG.error("{}: {} {} is left out, it failed: {}", mod, what, name(thing), t.toString(), t);
                LegacyLifecycle.cutShort(mod);
            }
        }
    }

    private static <T> String owner(T thing, Function<? super T, ?> owner, Throwable t) {
        try {
            Object said = owner.apply(thing);
            if (said instanceof String id) return id;
            if (said instanceof LegacyModRecord mod) return mod.legacyId;
            return Ledgers.ownerOf(said, t);
        } catch (RuntimeException | LinkageError e) {
            return Ledgers.ownerOfThrowable(t);
        }
    }

    /** A mod's object may fail in its own toString too. */
    private static String name(Object thing) {
        try {
            return String.valueOf(thing);
        } catch (Throwable t) {
            fatal(t);
            return thing.getClass().getName();
        }
    }

    /** Only what the game cannot go on after leaves a step (a stack overflow is an ordinary error of a mod). */
    private static void fatal(Throwable t) {
        if (t instanceof VirtualMachineError e && !(t instanceof StackOverflowError)) throw e;
    }
}
