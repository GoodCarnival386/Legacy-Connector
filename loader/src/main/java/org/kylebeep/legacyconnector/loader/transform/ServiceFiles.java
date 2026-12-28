package org.kylebeep.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The {@code META-INF/services} files of a translated jar, the last step before it is written. */
final class ServiceFiles {
    private ServiceFiles() {}

    private static final String FOLDER = "META-INF/services/";

    /**
     * Leaves out the lines that name a provider class the jar does not contain (a library relocated without its service files, a class left out here).
     *
     * <p>On the single class path of the old game such a line did nothing until somebody asked for that service, and then it was an error. The module system
     * reads it at once: the provider's package becomes a package of the jar's module, and when another module exports that package no mod loads. The line
     * is not pointed at the relocated class: the old game never offered that one either, and it implements the relocated interface, not the named one.
     * A class in a nested jar does not count: that jar is a module of its own, or is not loaded.
     *
     * @param classes the jar's class files ({@code a/b/C.class})
     */
    static void dropDangling(Map<String, byte[]> resources, Set<String> classes, List<String> notes) {
        List<String> dropped = new ArrayList<>();
        for (String name : new ArrayList<>(resources.keySet())) {
            if (!name.startsWith(FOLDER)) continue;
            StringBuilder kept = new StringBuilder();
            int before = dropped.size();
            boolean any = false;
            for (String line : new String(resources.get(name), StandardCharsets.UTF_8).split("\\R")) {
                int hash = line.indexOf('#');
                String provider = (hash >= 0 ? line.substring(0, hash) : line).strip();
                if (!provider.isEmpty() && (!isBinaryClassName(provider) || !classes.contains(provider.replace('.', '/') + ".class"))) {
                    dropped.add(provider);
                    continue;
                }
                any |= !provider.isEmpty();
                kept.append(line).append('\n');
            }
            if (dropped.size() == before) continue;
            if (any) resources.put(name, kept.toString().getBytes(StandardCharsets.UTF_8));
            else resources.remove(name);
        }
        if (!dropped.isEmpty()) notes.add("Service file line(s) naming a class the jar does not have, left out: " + String.join(", ", dropped));
    }

    private static boolean isBinaryClassName(String name) {
        String[] parts = name.split("\\.", -1);
        for (String part : parts) {
            if (part.isEmpty() || !Character.isJavaIdentifierStart(part.codePointAt(0))) return false;
            for (int i = Character.charCount(part.codePointAt(0)); i < part.length();) {
                int cp = part.codePointAt(i);
                if (!Character.isJavaIdentifierPart(cp)) return false;
                i += Character.charCount(cp);
            }
        }
        return parts.length > 1;
    }
}
