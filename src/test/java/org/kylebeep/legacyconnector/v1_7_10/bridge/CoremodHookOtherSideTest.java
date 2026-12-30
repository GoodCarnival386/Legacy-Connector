package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;

/**
 * A coremod keeps the hooks of both sides in one class. The patched 1.7.10 game called each hook itself, so on a dedicated server a rendering hook's
 * parameter types were never loaded and the others ran. The layer looks the hook up; that must not load the types of the other hooks either.
 */
class CoremodHookOtherSideTest {
    /** A class the dedicated server refuses. */
    public static class ClientOnly {}

    public static class Hooks {
        public static void render(ClientOnly renderer) {}

        public static int digSpeed(int speed) {
            return speed * 2;
        }
    }

    private static Class<?> onServer() throws ClassNotFoundException {
        return new ClassLoader(CoremodHookOtherSideTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.equals(ClientOnly.class.getName())) throw new RuntimeException("Attempted to load class " + name + " for invalid dist DEDICATED_SERVER");
                if (!name.equals(Hooks.class.getName())) return super.loadClass(name, resolve);
                synchronized (getClassLoadingLock(name)) {
                    Class<?> done = findLoadedClass(name);
                    if (done != null) return done;
                    try (InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                        byte[] bytes = in.readAllBytes();
                        return defineClass(name, bytes, 0, bytes.length);
                    } catch (IOException e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
            }
        }.loadClass(Hooks.class.getName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void aRenderingHookOfTheSameClassDoesNotStopTheOthers() throws Throwable {
        Class<?> hooks = onServer();
        assertThrows(RuntimeException.class, hooks::getDeclaredMethods);
        Field modsField = LegacyMods.class.getDeclaredField("MODS");
        modsField.setAccessible(true);
        List<LegacyModRecord> mods = (List<LegacyModRecord>) modsField.get(null);
        List<LegacyModRecord> previous = new ArrayList<>(mods);
        var meta = new com.google.gson.JsonObject();
        meta.addProperty("modernId", "test");
        LegacyModRecord rec = new LegacyModRecord("1.7.10", "test", hooks.getName(), null, null, meta);
        rec.mainClass = hooks;
        try {
            mods.clear();
            mods.add(rec);
            var listed = new CoremodSites.Listed("x#head", hooks.getName().replace('.', '/'), "digSpeed", "(I)I", "");
            Method bind = CoremodSites.class.getDeclaredMethod("bind", CoremodSites.Listed.class, Class[].class, boolean.class, Class.class, String.class);
            bind.setAccessible(true);
            Object bound = bind.invoke(null, listed, new Class<?>[] {int.class}, false, int.class, null);
            assertNotNull(bound, "the hook binds");
            Field handleField = bound.getClass().getDeclaredField("handle");
            handleField.setAccessible(true);
            assertEquals(8, ((MethodHandle) handleField.get(bound)).invoke(new Object[] {4}));
        } finally {
            mods.clear();
            mods.addAll(previous);
        }
    }
}
