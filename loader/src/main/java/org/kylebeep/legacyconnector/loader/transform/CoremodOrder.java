package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyModDecl;
import org.objectweb.asm.ClassReader;

/**
 * The order in which legacy coremods are shown the classes of the mod set: the jars a mod depends on before it, and in each jar a superclass before
 * the classes that extend it.
 *
 * <p>Some class transformers remember what they have seen. One access transformer rewrites a class only when it knows its superclasses up to a
 * Minecraft class it opened; on LaunchWrapper it loaded the missing superclass itself. Shown the classes in the order several threads happened to
 * read them, it rewrote other classes at every start, so two translations of the same mods were not the same.</p>
 */
public final class CoremodOrder {
    private CoremodOrder() {}

    /** The jars by file name, each after the jars of the mods it names as a dependency. The order the list came in does not matter. */
    public static List<LegacyJar> jars(List<LegacyJar> jars) {
        List<LegacyJar> byName = new ArrayList<>(jars);
        byName.sort(Comparator.comparing((LegacyJar j) -> j.fileName().toLowerCase(Locale.ROOT)).thenComparing(LegacyJar::fileName));
        Map<String, LegacyJar> owners = new HashMap<>();
        for (LegacyJar jar : byName) for (LegacyModDecl mod : jar.mods) owners.putIfAbsent(id(mod.legacyId), jar);
        Map<LegacyJar, Set<LegacyJar>> first = new HashMap<>();
        for (LegacyJar jar : byName) {
            for (LegacyModDecl mod : jar.mods) {
                for (LegacyModDecl.Dependency d : mod.parsedDependencies()) {
                    LegacyJar other = owners.get(id(d.legacyId()));
                    if (other == null || other == jar) continue;
                    if (d.ordering().equals("BEFORE")) first.computeIfAbsent(other, k -> new LinkedHashSet<>()).add(jar);
                    else first.computeIfAbsent(jar, k -> new LinkedHashSet<>()).add(other);
                }
            }
        }
        Set<LegacyJar> out = new LinkedHashSet<>();
        Set<LegacyJar> entered = new java.util.HashSet<>();
        for (LegacyJar jar : byName) visit(jar, first, entered, out);
        return new ArrayList<>(out);
    }

    /** Mods that name each other in a circle: the one met first comes last, the same way each time. */
    private static void visit(LegacyJar jar, Map<LegacyJar, Set<LegacyJar>> first, Set<LegacyJar> entered, Set<LegacyJar> out) {
        if (!entered.add(jar)) return;
        for (LegacyJar before : first.getOrDefault(jar, Set.of())) visit(before, first, entered, out);
        out.add(jar);
    }

    private static String id(String legacyId) {
        return legacyId == null ? "" : legacyId.toLowerCase(Locale.ROOT);
    }

    /** The class names of a jar, each after its superclass when that is in the jar too; otherwise in the order of the map. */
    static List<String> classes(Map<String, byte[]> classes) {
        Set<String> out = new LinkedHashSet<>();
        ArrayDeque<String> chain = new ArrayDeque<>();
        for (String name : classes.keySet()) {
            for (String next = name; next != null && classes.containsKey(next) && !out.contains(next) && !chain.contains(next); next = superName(classes.get(next))) chain.push(next);
            while (!chain.isEmpty()) out.add(chain.pop());
        }
        return new ArrayList<>(out);
    }

    private static String superName(byte[] bytes) {
        try {
            return new ClassReader(bytes).getSuperName();
        } catch (RuntimeException unreadable) {
            return null; // reported when the jar itself is translated
        }
    }
}
