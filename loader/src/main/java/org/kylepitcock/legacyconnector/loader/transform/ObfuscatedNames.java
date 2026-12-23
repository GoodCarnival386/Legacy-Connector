package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * Jars for 1.7.10 to 1.12.2 that name Minecraft by its obfuscated names ({@code ave.A()Lave;}). Nearly all mods of these versions are in SRG names, but Forge
 * renamed every class it loaded from obfuscated to SRG names (FMLDeobfuscatingRemapper), so a jar that skipped the reobfuscation to SRG ran as well. The same step
 * is done here before anything else looks at the classes, with the table of the version the jar was built for: the letters mean other classes in each version.
 * (1.4.7 to 1.6.4 jars are named by {@link LegacyRemapper} itself.) Unlike Forge's, a class the jar itself has in the default package keeps its name.
 */
final class ObfuscatedNames {
    private ObfuscatedNames() {}

    static List<String> apply(LegacyJar jar, Map<String, byte[]> classes) {
        LegacyVersion family = jar.version.family();
        if (family != LegacyVersion.V1_7_10 && family != LegacyVersion.V1_12_2 || jar.version.numericIds()) return List.of();
        LegacyVersion built = jar.sourceVersion != null ? jar.sourceVersion : jar.version;
        Map<String, Set<String>> users = new HashMap<>();
        Set<String> named = new TreeSet<>();
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            Set<String> bare = bareClasses(e.getValue());
            bare.removeIf(classes::containsKey);
            if (bare.isEmpty()) continue;
            users.put(e.getKey(), bare);
            named.addAll(bare);
        }
        if (users.isEmpty()) return List.of();
        NotchNames table = NotchNames.get(built.id());
        if (table.isEmpty()) {
            // a jar's reference to a class of a missing mod in the default package looks the same: only the obfuscator's short names are worth a line
            named.removeIf(n -> n.length() > 3);
            return named.size() < 3 ? List.of() : List.of("Names Minecraft by obfuscated names of " + built.id() + ", for which there is no table (" + first(named) + ")");
        }
        named.removeIf(n -> table.mcpClass(n) == null);
        if (named.isEmpty()) return List.of();

        Map<String, String[]> locals = new HashMap<>();
        classes.forEach((name, bytes) -> {
            ClassReader r = new ClassReader(bytes);
            String[] up = new String[1 + r.getInterfaces().length];
            up[0] = r.getSuperName();
            System.arraycopy(r.getInterfaces(), 0, up, 1, up.length - 1);
            locals.put(r.getClassName(), up);
        });
        Remapper names = new Remapper() {
            @Override
            public String map(String type) {
                if (type.indexOf('/') >= 0 || locals.containsKey(type)) return type;
                String mcp = table.mcpClass(type);
                return mcp == null ? type : mcp;
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                if (owner.startsWith("[") || name.startsWith("<")) return name;
                String srg = table.method(owner, name, desc, locals);
                return srg == null ? name : srg;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String srg = table.field(owner, name, desc, locals);
                return srg == null ? name : srg;
            }
        };
        // every class: one that names no game class itself can still call an inherited member through another class of the jar
        classes.replaceAll((name, bytes) -> {
            ClassWriter w = new ClassWriter(0);
            new ClassReader(bytes).accept(new ClassRemapper(w, names), 0);
            return w.toByteArray();
        });
        return List.of("Names Minecraft by the obfuscated names of " + built.id() + ": " + named.size() + " class(es) and their members are named as Forge did when it loaded them");
    }

    private static String first(Set<String> names) {
        return String.join(", ", names.stream().limit(5).toList());
    }

    /** The classes without a package a class refers to, in class constants and in descriptors. */
    private static Set<String> bareClasses(byte[] bytes) {
        Set<String> out = new HashSet<>();
        ClassReader r = new ClassReader(bytes);
        char[] buffer = new char[r.getMaxStringLength()];
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0) continue;
            int tag = bytes[at - 1];
            if (tag == 7) {
                String name = r.readUTF8(at, buffer);
                if (name.startsWith("[")) fromDescriptor(name, out);
                else if (name.indexOf('/') < 0) out.add(name);
            } else if (tag == 12) {
                fromDescriptor(r.readUTF8(at + 2, buffer), out);
            }
            if (tag == 5 || tag == 6) i++;
        }
        return out;
    }

    private static void fromDescriptor(String desc, Set<String> out) {
        for (int i = desc.indexOf('L'); i >= 0; ) {
            int end = desc.indexOf(';', i);
            if (end < 0) return;
            String name = desc.substring(i + 1, end);
            if (name.indexOf('/') < 0) out.add(name);
            i = desc.indexOf('L', end);
        }
    }
}
