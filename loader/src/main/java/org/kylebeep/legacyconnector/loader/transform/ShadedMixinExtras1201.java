package org.kylebeep.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * A MixinExtras a mod shades under a package of its own ({@code shadow/x/com/llamalad7/mixinextras}). NeoForge ships MixinExtras, and the old copy
 * works through Mixin internals that NeoForge's Mixin has with other signatures. So the mod's classes name the platform's copy instead, and the
 * shaded classes and the mixin config that starts them are left out. Only when the platform has every class of the copy that the mod's own classes
 * name; otherwise the jar is left as it is. (An unrelocated copy is dropped by {@code SplitPackageResolver}.)
 */
final class ShadedMixinExtras1201 {
    private ShadedMixinExtras1201() {}

    private static final String ROOT = "com/llamalad7/mixinextras/";

    /**
     * Changes {@code classes} and {@code other} in place; returns one line per copy replaced.
     *
     * @param platform whether the platform has this class file ({@code com/llamalad7/mixinextras/X.class})
     */
    static List<String> apply(Map<String, byte[]> classes, Map<String, byte[]> other, Predicate<String> platform) {
        Set<String> prefixes = new TreeSet<>();
        for (String name : classes.keySet()) {
            int at = name.indexOf("/" + ROOT);
            if (at > 0) prefixes.add(name.substring(0, at + 1));
        }
        List<String> notes = new ArrayList<>();
        for (String prefix : prefixes) {
            String copy = prefix + ROOT;
            Set<String> named = new TreeSet<>();
            Map<String, byte[]> moved = new LinkedHashMap<>();
            for (Map.Entry<String, byte[]> c : classes.entrySet()) {
                if (c.getKey().startsWith(copy)) continue;
                Set<String> mine = new TreeSet<>();
                try {
                    ClassReader reader = new ClassReader(c.getValue());
                    ClassWriter writer = new ClassWriter(0);
                    reader.accept(new ClassRemapper(writer, new Remapper() {
                        @Override
                        public String map(String internalName) {
                            if (!internalName.startsWith(copy)) return internalName;
                            mine.add(internalName.substring(prefix.length()));
                            return internalName.substring(prefix.length());
                        }
                    }), 0);
                    if (!mine.isEmpty()) moved.put(c.getKey(), writer.toByteArray());
                } catch (RuntimeException ignored) {
                    // an unreadable class is reported where it is read for translation
                }
                named.addAll(mine);
            }
            if (!named.stream().allMatch(n -> platform.test(n + ".class"))) continue;
            classes.putAll(moved);
            int before = classes.size();
            classes.keySet().removeIf(n -> n.startsWith(copy));
            String dotted = copy.replace('/', '.');
            other.entrySet().removeIf(e -> {
                if (!e.getKey().endsWith(".json")) return false;
                String json = new String(e.getValue(), StandardCharsets.UTF_8);
                return json.contains(dotted) && org.kylebeep.legacyconnector.loader.LenientJson.object(json) instanceof com.google.gson.JsonObject o && o.has("package");
            });
            notes.add("Shaded MixinExtras under " + prefix.replace('/', '.') + " replaced by NeoForge's: " + moved.size() + " class(es) of the mod name it, "
                    + (before - classes.size()) + " shaded class(es) left out");
        }
        return notes;
    }
}
