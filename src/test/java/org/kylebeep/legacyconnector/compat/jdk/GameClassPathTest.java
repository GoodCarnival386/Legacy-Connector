package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.core.flags.Flags;

/** A mod with content packs adds them to the game's class loader by reflection, which was a URLClassLoader up to Java 8. */
class GameClassPathTest {
    private static Method addUrl() throws Exception {
        Method m = ReflectionCompat.getDeclaredMethod(URLClassLoader.class, "addURL", URL.class);
        ReflectionCompat.setAccessible(m, true);
        return m;
    }

    private static Path zip(Path file, String entry) throws Exception {
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry(entry));
            out.closeEntry();
        }
        return file;
    }

    @Test
    void aFileAddedToTheGamesClassLoaderIsRememberedInsteadOfAnError(@TempDir Path dir) throws Exception {
        ClassLoader game = GameClassPathTest.class.getClassLoader();
        assertFalse(game instanceof URLClassLoader);
        URL here = zip(dir.resolve("here.zip"), "com/cars/ModelCar.class").toUri().toURL();
        URL late = zip(dir.resolve("late.zip"), "com/cars/ModelBus.class").toUri().toURL();
        URL plain = zip(dir.resolve("plain.zip"), "cars/car.txt").toUri().toURL();
        String before = System.getProperty(Flags.CONTENT_PACKS.property(), "");
        System.setProperty(Flags.CONTENT_PACKS.property(), dir.resolve("here.zip").toAbsolutePath().normalize().toString());
        try {
            for (URL url : new URL[] {here, late, plain}) assertNull(ReflectionCompat.invoke(addUrl(), game, url));
        } finally {
            System.setProperty(Flags.CONTENT_PACKS.property(), before);
        }
        assertEquals(GameClassPath.TRANSLATED, GameClassPath.addedFiles().get(here.toString()));
        assertEquals(GameClassPath.NOT_TRANSLATED, GameClassPath.addedFiles().get(late.toString()));
        assertEquals(GameClassPath.NO_CLASSES, GameClassPath.addedFiles().get(plain.toString()));
    }

    @Test
    void aRealUrlClassLoaderStillGetsIt(@TempDir Path dir) throws Exception {
        URL url = zip(dir.resolve("own.zip"), "a.txt").toUri().toURL();
        try (var own = new URLClassLoader(new URL[0])) {
            assertFalse(GameClassPath.added(addUrl(), own, new Object[] {url}));
            Method m = addUrl();
            if (m.canAccess(own)) {
                ReflectionCompat.invoke(m, own, url);
                assertArrayEquals(new URL[] {url}, own.getURLs());
            }
        }
        assertFalse(GameClassPath.addedFiles().containsKey(url.toString()));
    }

    @Test
    void otherCallsAreMade() throws Exception {
        Method loadClass = ClassLoader.class.getMethod("loadClass", String.class);
        assertFalse(GameClassPath.added(loadClass, GameClassPathTest.class.getClassLoader(), new Object[] {"java.lang.String"}));
        assertEquals(String.class, ReflectionCompat.invoke(loadClass, GameClassPathTest.class.getClassLoader(), "java.lang.String"));
        assertFalse(GameClassPath.added(addUrl(), null, new Object[] {null}));
        assertTrue(GameClassPath.added(addUrl(), GameClassPathTest.class.getClassLoader(), new Object[] {null}));
    }
}
