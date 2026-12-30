package org.kylebeep.legacyconnector.v1_18_2.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Mods register their overlays side by side during client setup, and the first of them sets the class of the game's own elements up, which registers
 * those. A thread that holds the registry's lock must not be the one to ask for that class: two of them would wait for each other for ever.
 */
class OverlayRegistryLock1182Test {
    private static final String PACKAGE = OverlayRegistryLock1182Test.class.getPackageName() + ".";

    /** The package's classes anew: in the shared ones another test may have set the elements up already. */
    private static final class Fresh extends ClassLoader {
        Fresh() {
            super(OverlayRegistryLock1182Test.class.getClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> found = findLoadedClass(name);
                if (found == null && name.startsWith(PACKAGE)) {
                    try (var in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                        byte[] code = in.readAllBytes();
                        found = defineClass(name, code, 0, code.length);
                    } catch (java.io.IOException e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
                return found != null ? found : super.loadClass(name, resolve);
            }
        }
    }

    private Class<?> registry, overlay;
    private final List<String> underLock = new ArrayList<>();

    @BeforeEach
    void fresh() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
        var loader = new Fresh();
        registry = Class.forName(PACKAGE + "OverlayRegistry1182", true, loader);
        overlay = Class.forName(PACKAGE + "IIngameOverlay1182", true, loader);
    }

    /** An overlay that notes when it is looked up (a map asks its hash code) by a thread holding the registry's lock. */
    private Object overlay(String name) {
        return Proxy.newProxyInstance(overlay.getClassLoader(), new Class<?>[] {overlay}, (self, method, args) -> switch (method.getName()) {
            case "hashCode" -> {
                if (Thread.holdsLock(registry)) underLock.add(name);
                yield System.identityHashCode(self);
            }
            case "equals" -> self == args[0];
            case "toString" -> name;
            default -> null;
        });
    }

    private void beside(String method, Object other, String name) throws Exception {
        registry.getMethod(method, overlay, String.class, overlay).invoke(null, other, name, overlay(name));
    }

    @Test
    void theNeighbourIsLookedUpBeforeTheLock() throws Exception {
        beside("registerOverlayAbove", overlay("neighbour"), "above");
        beside("registerOverlayBelow", overlay("neighbour"), "below");
        assertFalse(underLock.contains("neighbour"), "the neighbour's layer was looked up under the registry's lock");
    }

    @Test
    void theGamesElementsComeBeforeTheFirstMod() throws Exception {
        registry.getMethod("registerOverlayTop", String.class, overlay).invoke(null, "a mod's", overlay("a mod's"));
        var names = new ArrayList<String>();
        for (Object entry : (List<?>) registry.getMethod("orderedEntries").invoke(null)) names.add((String) entry.getClass().getMethod("getDisplayName").invoke(entry));
        assertEquals("Vignette", names.get(0));
        assertEquals("a mod's", names.get(names.size() - 1));
        assertEquals(27, names.size());
    }
}
