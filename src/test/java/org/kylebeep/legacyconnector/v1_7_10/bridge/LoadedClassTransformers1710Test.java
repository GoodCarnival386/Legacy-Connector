package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.tools.ToolProvider;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModClassLoader;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.IClassTransformer;
import legacyconnector.v1_7_10.net.minecraft.launchwrapper.Launch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A mod that finds its handlers with its class transformer while it loads the classes by name gets them to see, as LaunchWrapper gave them. */
public class LoadedClassTransformers1710Test {
    /** The classes transformers were shown: transformer and class name. */
    public static final List<String> SEEN = new ArrayList<>();

    private static final Map<String, String> MOD = Map.of(
            "Transformer", """
                    package %1$s;
                    public class Transformer implements legacyconnector.v1_7_10.net.minecraft.launchwrapper.IClassTransformer {
                        public byte[] transform(String name, String transformedName, byte[] bytes) {
                            org.kylebeep.legacyconnector.v1_7_10.bridge.LoadedClassTransformers1710Test.SEEN.add("%1$s " + transformedName + " " + (bytes.length > 0));
                            if (transformedName.endsWith("Breaks")) throw new IllegalStateException();
                            return null;
                        }
                    }""",
            "Handlers", "package %1$s; public class Handlers {}",
            "Breaks", "package %1$s; public class Breaks {}",
            "Mod", """
                    package %1$s;
                    public class Mod implements java.util.function.Consumer<Object[]> {
                        public void accept(Object[] o) {
                            try { o[1] = org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat.forName((String) o[1], false, (ClassLoader) o[0]); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
                        }
                    }""");

    private static URLClassLoader jar(Path dir, String pkg, ClassLoader parent) throws Exception {
        List<String> args = new ArrayList<>(List.of("-proc:none", "-cp", System.getProperty("java.class.path"), "-d", dir.toString()));
        for (var e : MOD.entrySet()) {
            Path file = dir.resolve("src").resolve(e.getKey() + ".java");
            Files.createDirectories(file.getParent());
            Files.writeString(file, e.getValue().formatted(pkg));
            args.add(file.toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
        return new URLClassLoader(new URL[] {dir.toUri().toURL()}, parent);
    }

    @SuppressWarnings("unchecked")
    private static Class<?> load(ClassLoader mod, String pkg, ClassLoader with, String name) throws Exception {
        Object[] ask = {with, name};
        ((Consumer<Object[]>) mod.loadClass(pkg + ".Mod").getConstructor().newInstance()).accept(ask);
        return (Class<?>) ask[1];
    }

    @Test
    void theLoadingModsOwnTransformersSeeTheClassOnce(@TempDir Path one, @TempDir Path two) throws Exception {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(one);
        var transformers = Launch.classLoader.getTransformers();
        var before = List.copyOf(transformers);
        SEEN.clear();
        try (var first = jar(one, "first", getClass().getClassLoader()); var second = jar(two, "second", first)) {
            transformers.add((IClassTransformer) first.loadClass("first.Transformer").getConstructor().newInstance());
            transformers.add((IClassTransformer) second.loadClass("second.Transformer").getConstructor().newInstance());
            var modLoader = new ModClassLoader(second);
            assertSame(second.loadClass("second.Handlers"), load(second, "second", modLoader, "second.Handlers"));
            assertEquals(List.of("second second.Handlers true"), SEEN, "not to another jar's transformer");
            load(second, "second", new ModClassLoader(second), "second.Handlers");
            assertEquals(1, SEEN.size(), "once");
            load(first, "first", modLoader, "second.Mod");
            assertEquals(List.of("second second.Handlers true", "first second.Mod true"), SEEN, "a class of another mod too");
            assertNotNull(load(second, "second", modLoader, "second.Breaks"), "a transformer that fails does not take the class away");
            load(second, "second", modLoader, "java.util.ArrayDeque");
            load(second, "second", modLoader, "legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event");
            assertEquals(3, SEEN.size());
        } finally {
            transformers.clear();
            transformers.addAll(before);
        }
    }

    @Test
    void theBusKnowsWhoOwnsItsListeners() throws Exception {
        var field = legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.EventBus.class.getDeclaredField("listenerOwners");
        field.setAccessible(true);
        assertNotNull(field.get(new legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.EventBus()));
    }
}
