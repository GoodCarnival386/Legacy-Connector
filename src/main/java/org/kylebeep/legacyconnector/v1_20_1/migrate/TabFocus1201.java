package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Up to 1.19.2 the Tab key asked a screen or widget {@code changeFocus(boolean)} and it decided where the focus went; 1.21.1 asks
 * {@code nextFocusPath} instead, so a translated mod's own override was never called from the keyboard.
 */
public final class TabFocus1201 {
    private static final ClassValue<Method> OWN = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            return ShareTags1201.hosted(type, boolean.class, "changeFocus", boolean.class);
        }
    };

    private TabFocus1201() {}

    /** The mod's own answer to a Tab step, or null when its class has no {@code changeFocus}. */
    public static Boolean asked(Object listener, boolean forward) {
        Method own = OWN.get(listener.getClass());
        if (own == null) return null;
        try {
            return (Boolean) own.invoke(listener, forward);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
