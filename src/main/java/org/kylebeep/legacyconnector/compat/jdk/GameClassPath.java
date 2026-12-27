package org.kylebeep.legacyconnector.compat.jdk;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.core.degraded.Ledgers;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Files a legacy mod adds to the game's class path: up to Java 8 the class loader of the game was a {@code URLClassLoader}, and mods with content packs
 * called its protected {@code addURL} by reflection. Today's takes no files, and the call threw, which also cost the mod what it does next (register the
 * packs' textures). So the call does nothing here: the classes of the packs that lay in the mod's folder at launch were translated with the mod
 * ({@code ContentPackClasses} in the loader) and are found under their names. A file that was not there then is noted.
 */
public final class GameClassPath {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ClassPath");
    private static final Method ADD_URL = addUrl();
    /** What was added, with whether its classes are there. */
    private static final Map<String, String> ADDED = new ConcurrentHashMap<>();

    private GameClassPath() {}

    private static Method addUrl() {
        try {
            return URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /** Whether the reflective call was a file added to a class loader that takes none (the game's, a mod's): it is noted and must not be made. */
    static boolean added(Method method, Object target, Object[] args) {
        if (!method.equals(ADD_URL) || !(target instanceof ClassLoader)) return false;
        boolean real = target instanceof URLClassLoader;
        if (real && !JdkCompat.isView((URLClassLoader) target)) return false;
        if (args != null && args.length == 1 && args[0] instanceof URL url) note(url);
        return !real;
    }

    private static void note(URL url) {
        try {
            if (ADDED.containsKey(url.toString())) return;
            String state = state(url);
            if (ADDED.putIfAbsent(url.toString(), state) != null) return;
            String owner = Ledgers.ownerFromStack();
            LOG.info("{} added {} to the class path: {} ({} files so far)", owner, name(url), state, ADDED.size());
            if (state.equals(NOT_TRANSLATED)) Ledgers.count(Degraded.Category.OTHER, owner, "class path: " + name(url) + ": " + state, 1);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("{} could not be looked at", url, e);
        }
    }

    static final String TRANSLATED = "its classes were translated at launch";
    static final String NO_CLASSES = "it has no classes";
    static final String NOT_TRANSLATED = "its classes were not translated at launch and are missing; restart the game if the file is new";

    /** What was added so far, by address. */
    public static Map<String, String> addedFiles() {
        return Map.copyOf(ADDED);
    }

    private static String state(URL url) {
        if (!"file".equals(url.getProtocol())) return NOT_TRANSLATED;
        Path file;
        try {
            file = Path.of(url.toURI()).toAbsolutePath().normalize();
        } catch (java.net.URISyntaxException | RuntimeException e) {
            file = new File(url.getPath()).toPath().toAbsolutePath().normalize();
        }
        Set<Path> translated = new HashSet<>();
        for (String line : Flags.CONTENT_PACKS.get("").split("\n")) if (!line.isBlank()) translated.add(Path.of(line));
        if (translated.contains(file)) return TRANSLATED;
        if (java.nio.file.Files.isDirectory(file)) return java.util.stream.Stream.of("com", "net", "org").map(file::resolve).anyMatch(java.nio.file.Files::isDirectory) ? NOT_TRANSLATED : NO_CLASSES;
        try (ZipFile zip = new ZipFile(file.toFile())) {
            return zip.stream().anyMatch(e -> e.getName().endsWith(".class")) ? NOT_TRANSLATED : NO_CLASSES;
        } catch (java.io.IOException e) {
            return "it cannot be read";
        }
    }

    private static String name(URL url) {
        String path = url.getPath().replaceAll("/+$", "");
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
