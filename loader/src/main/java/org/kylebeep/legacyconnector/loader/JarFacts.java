package org.kylebeep.legacyconnector.loader;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * What a launch knows about a jar besides its files. Most of it is read from the jar, but the rest of the mod set changes some of it before the translation
 * (a library's coremod is turned off, a mod's declaration is taken out, a container gets listed), so a translation kept for another set has to compare it.
 * Every field counts unless it is named here, so that a field added later is compared without anybody thinking of it.
 */
public final class JarFacts {
    /** Where the jar lies, texts for the report, what a translation itself writes, and the adopted files (part of the entry's name). */
    static final Set<String> LEFT_OUT = Set.of("path", "sourceDir", "bundledIn", "notes", "mixinConfigResources", "mixinHooks", "adoptedResources");

    private JarFacts() {}

    public static String of(LegacyJar jar) {
        return fields(jar, LEFT_OUT);
    }

    private static String fields(Object of, Set<String> leftOut) {
        StringBuilder out = new StringBuilder("{");
        Field[] fields = of.getClass().getDeclaredFields();
        Arrays.sort(fields, Comparator.comparing(Field::getName));
        for (Field f : fields) {
            if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic() || leftOut.contains(f.getName())) continue;
            try {
                f.setAccessible(true);
                out.append(f.getName()).append('=').append(text(f.get(of))).append(';');
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return out.append('}').toString();
    }

    private static String text(Object value) {
        if (value == null) return "null";
        if (value instanceof String s) return s.length() + ":" + s;
        if (value instanceof LegacyModDecl decl) return fields(decl, Set.of("beside")) + (decl.beside == null ? "" : " beside " + fields(decl.beside, Set.of("beside")));
        if (value instanceof Object[] array) return text(Arrays.asList(array));
        if (value instanceof Collection<?> all) {
            List<String> texts = new ArrayList<>();
            for (Object o : all) texts.add(text(o));
            return (value instanceof Set<?> ? new TreeSet<>(texts) : texts).toString();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, String> texts = new TreeMap<>();
            map.forEach((k, v) -> texts.put(text(k), text(v)));
            return texts.toString();
        }
        if (value instanceof Boolean || value instanceof Number || value instanceof Character || value instanceof Enum<?> || value instanceof Path) return value.toString();
        throw new IllegalStateException("no text for a " + value.getClass().getName());
    }
}
