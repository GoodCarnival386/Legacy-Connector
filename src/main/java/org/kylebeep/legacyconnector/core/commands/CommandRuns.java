package org.kylebeep.legacyconnector.core.commands;

import java.lang.reflect.Field;
import net.minecraft.commands.Commands;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * Commands that old code runs. Up to 1.20.2 a command had ended when the call that ran it returned, also where another command was at work; the game now
 * puts such a command behind the one at work, so its caller goes on before anything has happened.
 */
public final class CommandRuns {
    private CommandRuns() {}

    private static volatile ThreadLocal<Object> current;

    /** {@code Commands.CURRENT_EXECUTION_CONTEXT}: what the command at work on this thread queues into. */
    @SuppressWarnings("unchecked")
    private static ThreadLocal<Object> current() throws ReflectiveOperationException {
        ThreadLocal<Object> c = current;
        if (c == null) {
            Field f = Declared.field(Commands.class, "CURRENT_EXECUTION_CONTEXT");
            f.setAccessible(true);
            current = c = (ThreadLocal<Object>) f.get(null);
        }
        return c;
    }

    /** A command is at work on this thread. */
    public static boolean running() {
        try {
            return current().get() != null;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** The commands {@code run} gives to the game have run when this returns. */
    public static void atOnce(Runnable run) {
        ThreadLocal<Object> at;
        try {
            at = current();
        } catch (ReflectiveOperationException e) {
            run.run();
            return;
        }
        Object outer = at.get();
        if (outer == null) {
            run.run();
            return;
        }
        at.set(null);
        try {
            run.run();
        } finally {
            at.set(outer);
        }
    }
}
