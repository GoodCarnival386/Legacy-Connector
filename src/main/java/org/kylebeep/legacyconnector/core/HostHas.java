package org.kylebeep.legacyconnector.core;

/**
 * What the running NeoForge has. The layer is compiled against the newest 21.1 build but its declared range starts at the first, and NeoForge added members
 * within 21.1; a call to one of those asks here first and does without it on an older build.
 */
public final class HostHas {
    private HostHas() {}

    public static boolean method(Class<?> owner, String name, Class<?>... parameters) {
        try {
            owner.getMethod(name, parameters);
            return true;
        } catch (NoSuchMethodException | LinkageError e) {
            return false;
        }
    }

    public static boolean type(String name) {
        try {
            Class.forName(name, false, HostHas.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
