package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.EmbeddedJar;

/** A coremod that reads java/lang/Object for every class it is shown gets the file each time, looked up once; everything else is looked up as before. */
class CoremodJdkClassFilesTest {
    @TempDir(cleanup = CleanupMode.NEVER)
    Path dir;

    @Test
    void aJdkClassFileIsLookedUpOnce() throws Exception {
        Path api = dir.resolve("api.jar"), mod = dir.resolve("mod");
        EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/1.7.10").extract(api);
        Files.createDirectories(mod.resolve("a"));
        Files.write(mod.resolve("a/B.class"), new byte[] {1});
        List<String> asked = new ArrayList<>();
        ClassLoader game = new ClassLoader(ClassLoader.getPlatformClassLoader()) {
            @Override
            public URL getResource(String name) {
                asked.add(name);
                return super.getResource(name);
            }
        };
        try (URLClassLoader types = new URLClassLoader(new URL[] {api.toUri().toURL()}, getClass().getClassLoader())) {
            Class<?> type = types.loadClass("net.minecraft.launchwrapper.LaunchClassLoader");
            try (URLClassLoader loader = (URLClassLoader) type.getConstructor(URL[].class, ClassLoader.class).newInstance(new URL[] {mod.toUri().toURL()}, game)) {
                byte[] object = Object.class.getResourceAsStream("Object.class").readAllBytes();
                for (int i = 0; i < 3; i++) assertArrayEquals(object, read(loader, "java/lang/Object.class"));
                assertEquals(List.of("java/lang/Object.class"), asked);
                asked.clear();
                for (int i = 0; i < 2; i++) {
                    assertArrayEquals(new byte[] {1}, read(loader, "a/B.class"));
                    assertNull(loader.getResourceAsStream("a/Missing.class"));
                    assertNull(loader.getResourceAsStream("java/lang/NoSuchClass.class"));
                }
                assertEquals(6, asked.size(), "a mod's file and a missing one may change while jars are added");
            }
        }
    }

    @Test
    void filteringKeepsParentResourcesAndTheJdkCacheIntact() throws Exception {
        Path api = dir.resolve("api.jar"), mod = dir.resolve("mod"), parent = dir.resolve("parent");
        EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/1.7.10").extract(api);
        Files.createDirectories(mod.resolve("a"));
        Files.createDirectories(parent.resolve("a"));
        Files.write(mod.resolve("a/Shared.class"), new byte[] {1});
        Files.write(mod.resolve("a/Local.class"), new byte[] {1});
        Files.write(parent.resolve("a/Shared.class"), new byte[] {2});
        try (URLClassLoader game = new URLClassLoader(new URL[] {parent.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
                URLClassLoader types = new URLClassLoader(new URL[] {api.toUri().toURL()}, getClass().getClassLoader())) {
            Class<?> type = types.loadClass("net.minecraft.launchwrapper.LaunchClassLoader");
            try (URLClassLoader loader = (URLClassLoader) type.getConstructor(URL[].class, ClassLoader.class).newInstance(new URL[] {mod.toUri().toURL()}, game);
                    InputStream object = Object.class.getResourceAsStream("Object.class")) {
                type.getMethod("mcc$setClassFiles", java.util.function.UnaryOperator.class)
                        .invoke(loader, (java.util.function.UnaryOperator<byte[]>) bytes -> new byte[] {3});
                byte[] jdk = object.readAllBytes();
                for (int i = 0; i < 2; i++) assertArrayEquals(jdk, read(loader, "java/lang/Object.class"));
                assertArrayEquals(new byte[] {2}, read(loader, "a/Shared.class"));
                assertArrayEquals(new byte[] {3}, read(loader, "a/Local.class"));
                assertArrayEquals(new byte[] {3}, (byte[]) type.getMethod("getClassBytes", String.class).invoke(loader, "a.Shared"));
            }
        }
    }

    private static byte[] read(ClassLoader loader, String name) throws Exception {
        try (InputStream in = loader.getResourceAsStream(name)) {
            return in.readAllBytes();
        }
    }
}
