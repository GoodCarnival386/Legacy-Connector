package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * 1.4.7's game classes under the obfuscated names of 1.3.2, for the coremods of 1.3.2 jars (hosted as 1.4.7, {@link Notch125To147}). Such a transformer runs from
 * the jar as shipped and names its targets as 1.3.2 did: shown 1.4.7's class {@code agu} it patches whatever class has that name now. It is shown the class 1.4.7
 * has for 1.3.2's {@code agu} instead, and what it returns is renamed back. A class or member the join table does not have gets a name no transformer asks for.
 */
final class Notch132View {
    /** Prefix of a 1.4.7 class or member without a 1.3.2 counterpart, taken off again on the way back. */
    static final String UNJOINED = "mcc147$";

    private final Notch125To147.Table table;
    private final NotchNames n147;
    /** {@code M|F owner.name desc} of 1.4.7 to the 1.3.2 name. */
    private final Map<String, String> back = new HashMap<>();
    /** {@code M|F owner.name desc} as shown (1.3.2 owner and name, the 1.4.7 descriptor in 1.3.2's class names) to the 1.4.7 name: members 1.4 retyped too. */
    private final Map<String, String> forth = new HashMap<>();

    final Remapper toSource = new Remapper() {
        @Override
        public String map(String c) {
            String s = table.classesBack.get(c);
            return s != null ? s : isGame(c) && c.indexOf('/') < 0 ? UNJOINED + c : c;
        }

        @Override
        public String mapMethodName(String owner, String name, String desc) {
            return source("M", owner, name, desc);
        }

        @Override
        public String mapFieldName(String owner, String name, String desc) {
            return source("F", owner, name, desc);
        }
    };

    final Remapper toHost = new Remapper() {
        @Override
        public String map(String c) {
            return c.startsWith(UNJOINED) ? c.substring(UNJOINED.length()) : table.classes.getOrDefault(c, c);
        }

        @Override
        public String mapMethodName(String owner, String name, String desc) {
            return host("M", owner, name, desc);
        }

        @Override
        public String mapFieldName(String owner, String name, String desc) {
            return host("F", owner, name, desc);
        }
    };

    Notch132View(Notch125To147.Table table, NotchNames n147) {
        this.table = table;
        this.n147 = n147;
        // sorted: two 1.3.2 members joined to one of 1.4.7 give the same answer in every launch; members with the same descriptor before retyped ones
        for (boolean retyped : new boolean[] {false, true}) {
            for (var e : new java.util.TreeMap<>(table.members).entrySet()) {
                char kind = e.getKey().charAt(0);
                if (kind != 'M' && kind != 'F') continue; // unjoined and bridged rows name no member of 1.4.7's class
                String member = e.getKey().substring(2);
                int dot = member.indexOf('.');
                String owner = member.substring(0, dot), name = member.substring(dot + 1, member.lastIndexOf(' '));
                String[] to = e.getValue();
                if (!to[0].equals(table.classes.get(owner))) continue; // moved to another class: not a member of the class shown
                String shown = kind + " " + owner + "." + name + " " + toSource.mapDesc(to[2]);
                if (retyped == shown.equals(e.getKey())) continue;
                String key = kind + " " + to[0] + "." + to[1] + " " + to[2];
                // a name another member of the class is shown under already: this one stays without
                if (!back.containsKey(key) && forth.putIfAbsent(shown, to[1]) == null) back.put(key, name);
            }
        }
    }

    private boolean isGame(String c) {
        return n147.supertypes(c) != null;
    }

    private interface Lookup {
        String at(String owner147);
    }

    /** The first answer up the 1.4.7 hierarchy from {@code owner147}. */
    private String up(String owner147, Lookup lookup) {
        Set<String> seen = new HashSet<>();
        ArrayDeque<String> todo = new ArrayDeque<>();
        todo.add(owner147);
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (!seen.add(c)) continue;
            String found = lookup.at(c);
            if (found != null) return found;
            String[] supers = n147.supertypes(c);
            if (supers != null) for (String s : supers) if (s != null) todo.add(s);
        }
        return null;
    }

    private String source(String kind, String owner, String name, String desc) {
        if (name.startsWith("<") || !isGame(owner)) return name;
        String s = up(owner, c -> back.get(kind + " " + c + "." + name + " " + desc));
        // a member of a superclass whose name another member of this class is shown under would come back as that one
        if (s != null && host(kind, toSource.map(owner), s, toSource.mapDesc(desc)).equals(name)) return s;
        // an obfuscated member the table does not have; toString, run and the like keep their names
        String srg = kind.equals("M") ? n147.method(owner, name, desc, null) : n147.field(owner, name, null);
        return srg == null || srg.equals(name) ? name : UNJOINED + name;
    }

    private String host(String kind, String owner, String name, String desc) {
        if (name.startsWith(UNJOINED)) return name.substring(UNJOINED.length());
        String owner147 = toHost.map(owner);
        if (name.startsWith("<") || !isGame(owner147)) return name;
        String h = up(owner147, c -> {
            String shown = toSource.map(c);
            String key = kind + " " + shown + "." + name + " " + desc;
            String as = forth.get(key);
            if (as != null) return as;
            // the transformer's own references carry 1.3.2's descriptor
            String[] to = table.members.get(key);
            return to != null && to[0].equals(c) ? to[1] : null;
        });
        return h != null ? h : name;
    }

    private static byte[] remap(byte[] bytes, Remapper remapper) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassRemapper(w, remapper), 0);
        return w.toByteArray();
    }

    byte[] shown(byte[] bytes147) {
        return remap(bytes147, toSource);
    }

    byte[] back(byte[] bytes132) {
        return remap(bytes132, toHost);
    }
}
