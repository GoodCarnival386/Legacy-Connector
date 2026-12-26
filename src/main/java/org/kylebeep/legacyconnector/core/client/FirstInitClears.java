package org.kylebeep.legacyconnector.core.client;

import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * Up to 1.19.2 {@code Screen.init(minecraft, width, height)} emptied the widgets every time before {@code init()}. Since then the first call leaves them, and a
 * screen that had its buttons put in before (Mantle places the buttons of a side panel once with the window and once after the panel's own init) had them twice.
 */
public final class FirstInitClears {
    private static final ClassValue<Boolean> OLD = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> screen) {
            for (Class<?> c = screen; c != null && c != Object.class; c = c.getSuperclass()) if (cleared(LegacyCallers.sourceVersion(c))) return true;
            return false;
        }
    };

    private FirstInitClears() {}

    /** Whether the game of an in-place version emptied the widgets (read in Mojang's names: {@code Screen.initialized} is in 1.20.1, not in 1.19.2). */
    static boolean cleared(String version) {
        return version.matches("1\\.1[3-9](\\..*)?");
    }

    public static boolean of(Class<?> screen) {
        return OLD.get(screen);
    }
}
