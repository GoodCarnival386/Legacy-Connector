package org.kylebeep.legacyconnector.core.worldgen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.neoforged.fml.ModList;
import org.kylebeep.legacyconnector.core.TranslatedJars;
import org.slf4j.LoggerFactory;

/**
 * Which one-word names of structures also name something of another mod: a file or a folder of its resources ({@code textures/.../runes/}), or another
 * old mod's structure. Resource viewers list the files of a structure by the last word of its id alone, whatever mod they belong to, so such a
 * structure gets its mod's initials in front ({@code shadowworld:sw_runes}).
 */
final class SharedNames {
    private static final String SEVERAL = "*";
    private static final Pattern WORDS = Pattern.compile("[^A-Za-z0-9]+|(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");
    /** A structure's own name to the namespace that had it first. */
    private static final Map<String, String> STRUCTURES = new ConcurrentHashMap<>();
    /** Name of a file or folder to the jar it is in ({@link #SEVERAL}: more than one). */
    private static volatile Map<String, String> files;

    private SharedNames() {}

    static boolean shared(String namespace, String name) {
        String first = STRUCTURES.putIfAbsent(name, namespace);
        if (first != null && !first.equals(namespace)) return true;
        String jar = files().get(name);
        return jar != null && !jar.equals(jarOf(namespace));
    }

    /** {@code Shadow World} -> {@code sw}, {@code ChromatiCraft} -> {@code cc}; a name without words gives the namespace's first letter. */
    static String initials(String namespace, String displayName) {
        StringBuilder sb = new StringBuilder();
        for (String word : WORDS.split(displayName == null ? "" : displayName)) if (!word.isEmpty()) sb.append(word.charAt(0));
        String out = sb.toString().toLowerCase(Locale.ROOT);
        return out.isEmpty() ? namespace.substring(0, 1) : out;
    }

    static String initials(String namespace) {
        ModList mods = ModList.get();
        return initials(namespace, mods == null ? namespace : mods.getModContainerById(namespace).map(c -> c.getModInfo().getDisplayName()).orElse(namespace));
    }

    private static String jarOf(String namespace) {
        ModList mods = ModList.get();
        var file = mods == null ? null : mods.getModFileById(namespace);
        return file == null ? "" : file.getFile().getFilePath().toString();
    }

    private static Map<String, String> files() {
        Map<String, String> known = files;
        if (known != null) return known;
        ModList mods = ModList.get();
        if (mods == null) return Map.of(); // not loaded yet, or a test
        synchronized (SharedNames.class) {
            if (files == null) {
                String own = jarOf("legacyconnector");
                files = read(mods.getModFiles().stream().map(f -> f.getFile().getFilePath()).filter(p -> !p.toString().equals(own)).distinct().toList());
            }
            return files;
        }
    }

    /** The names of the files (without their endings) and folders of the jars, classes left out. */
    static Map<String, String> read(Collection<Path> jars) {
        Map<String, String> out = new ConcurrentHashMap<>();
        List.copyOf(jars).parallelStream().forEach(jar -> {
            String key = jar.toString();
            Consumer<String> path = p -> {
                if (p.endsWith(".class") || p.endsWith("/") || p.startsWith("META-INF/")) return;
                String[] parts = p.split("/");
                for (int i = 0; i < parts.length; i++) {
                    String part = parts[i];
                    int dot = i == parts.length - 1 ? part.indexOf('.') : -1;
                    out.merge((dot > 0 ? part.substring(0, dot) : part).toLowerCase(Locale.ROOT), key, (a, b) -> a.equals(b) ? a : SEVERAL);
                }
            };
            try {
                if (Files.isRegularFile(jar)) {
                    try (ZipFile zip = TranslatedJars.open(jar)) {
                        zip.stream().map(ZipEntry::getName).forEach(path);
                    }
                } else if (Files.isDirectory(jar)) {
                    try (Stream<Path> tree = Files.walk(jar)) {
                        tree.filter(Files::isRegularFile).forEach(f -> path.accept(jar.relativize(f).toString().replace('\\', '/')));
                    }
                }
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("LegacyConnector/Structures").debug("Could not list {}: {}", jar, e.toString());
            }
        });
        return out;
    }
}
