package org.kylebeep.legacyconnector.core.event;

import java.util.Set;

/**
 * Recognises a handler that can never work again: the static initializer of a class it uses threw, and the JVM refuses such a class for good ("Could not
 * initialize class X"). A handler of a mob's jump or tick then throws for every mob on every tick, while its next call cannot end otherwise.
 */
public final class DeadClass {
    /** The frames below which the code that posted the event begins: the guards and buses that call a legacy handler. */
    private static final Set<String> CALLERS = Set.of("org.kylebeep.legacyconnector.v1_20_1.LoadGuard1201", ReflectiveEventBus.class.getName());

    private DeadClass() {}

    /**
     * The name of the class that cannot be initialized when that is why the handler failed, else null. Null as well when the error comes out of another
     * event the handler caused: the broken class is then one of that event's handler, and this one may work the next time.
     */
    public static String of(Throwable t) {
        Throwable c = t;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            String name = name(c);
            if (name != null) return fromInnerEvent(c) ? null : name;
        }
        return null;
    }

    /** Why the class cannot be initialized: the first failure of its initializer, which the JVM keeps as a text once the class is refused. */
    public static String reason(Throwable t) {
        Throwable root = t;
        for (int i = 0; i < 16 && root.getCause() != null && root.getCause() != root; i++) root = root.getCause();
        String text = root instanceof ExceptionInInitializerError && root.getMessage() != null ? root.getMessage() : root.toString();
        return text.startsWith("Exception ") ? text.substring("Exception ".length()) : text;
    }

    private static String name(Throwable c) {
        String prefix = "Could not initialize class ", message = c.getMessage();
        if (c instanceof NoClassDefFoundError && message != null && message.startsWith(prefix)) return message.substring(prefix.length()).strip();
        if (!(c instanceof ExceptionInInitializerError)) return null;
        // the first use: the initializer's own frame names the class
        if (c.getCause() != null) for (StackTraceElement f : c.getCause().getStackTrace()) if (f.getMethodName().equals("<clinit>")) return f.getClassName();
        return "of the mod";
    }

    private static boolean fromInnerEvent(Throwable c) {
        for (StackTraceElement f : c.getStackTrace()) {
            if (CALLERS.contains(f.getClassName())) return false;
            if (f.getClassName().equals("net.neoforged.bus.EventBus") && f.getMethodName().equals("post")) return true;
        }
        return false;
    }
}
