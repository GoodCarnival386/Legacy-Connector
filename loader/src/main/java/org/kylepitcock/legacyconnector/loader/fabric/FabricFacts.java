package org.kylepitcock.legacyconnector.loader.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.transform.SoftLink1201;
import org.kylepitcock.legacyconnector.loader.transform.TranslationDeps;

/**
 * What the translation of one jar may ask about another one (or about the installed native mods), short enough to read at every launch: the classes with a
 * stamp, and the methods its mixins add per target class. A cached translation is used again when its questions ({@link TranslationDeps}) still get the
 * same answers, which this gives without opening the jars.
 */
final class FabricFacts {
    private static final String HEADER = "legacyconnector fabric facts 1";
    final Map<String, String> classes = new TreeMap<>();
    final Map<String, TreeSet<String>> added = new TreeMap<>();

    /** @param stamp what stands for the content of every class (the jar's digest), or null: each class stands for itself */
    static FabricFacts of(Collection<ClassInfo> infos, String stamp) {
        FabricFacts f = new FabricFacts();
        for (ClassInfo c : infos) {
            f.classes.put(c.name, stamp != null ? stamp : Integer.toHexString((c.superName + c.interfaces + c.mixinTargets + new TreeSet<>(c.mixinMethods)).hashCode()));
            if (!c.mixinMethods.isEmpty()) for (String t : c.mixinTargets) f.added.computeIfAbsent(t, k -> new TreeSet<>()).addAll(c.mixinMethods);
        }
        return f;
    }

    /** Null when there is no such file or it is not whole. */
    static FabricFacts read(Path file) {
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            if (lines.size() < 2 || !lines.get(0).equals(HEADER) || !lines.get(lines.size() - 1).equals("end")) return null;
            FabricFacts f = new FabricFacts();
            for (String l : lines.subList(1, lines.size() - 1)) {
                String[] p = l.split("\t");
                if (p.length != 3) return null;
                if (p[0].equals("c")) f.classes.put(p[1], p[2]);
                else f.added.computeIfAbsent(p[1], k -> new TreeSet<>()).add(p[2]);
            }
            return f;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    void write(Path file) throws IOException {
        List<String> lines = new ArrayList<>(List.of(HEADER));
        classes.forEach((k, v) -> lines.add("c\t" + k + "\t" + v));
        added.forEach((k, v) -> v.forEach(m -> lines.add("a\t" + k + "\t" + m)));
        lines.add("end");
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    /** {@code peer} and {@code mixin-adds} answers of a whole set; null for another kind of question. */
    static String answer(Collection<FabricFacts> set, String kind, String question) {
        TreeSet<String> out = new TreeSet<>();
        switch (kind) {
            case "peer" -> set.forEach(f -> {
                if (f.classes.containsKey(question)) out.add(f.classes.get(question));
            });
            case "mixin-adds" -> set.forEach(f -> out.addAll(f.added.getOrDefault(question, new TreeSet<>())));
            default -> {
                return null;
            }
        }
        return out.isEmpty() ? "-" : kind.equals("peer") ? String.join(",", out) : Integer.toHexString(out.hashCode()) + "/" + out.size();
    }

    /** The classes of the other jars as one jar's translation sees them: every lookup is a recorded question when the translation records. */
    static final class Peers extends AbstractMap<String, ClassInfo> implements SoftLink1201.PeerMixins {
        private final Map<String, ClassInfo> all;
        private final TranslationDeps.Answers answers;
        private Map<String, Set<String>> added;

        Peers(Map<String, ClassInfo> all, TranslationDeps.Answers answers) {
            this.all = all;
            this.answers = answers;
        }

        private void asked(String kind, Object key) {
            if (answers != null && key instanceof String name) TranslationDeps.record(kind, name, () -> answers.answer(kind, name));
        }

        @Override
        public Set<String> addedTo(String target) {
            asked("mixin-adds", target);
            if (added == null) {
                Map<String, Set<String>> by = new HashMap<>();
                for (ClassInfo c : all.values()) if (!c.mixinMethods.isEmpty()) for (String t : c.mixinTargets) by.computeIfAbsent(t, k -> new TreeSet<>()).addAll(c.mixinMethods);
                added = by;
            }
            return added.getOrDefault(target, Set.of());
        }

        @Override
        public ClassInfo get(Object key) {
            asked("peer", key);
            return all.get(key);
        }

        @Override
        public ClassInfo getOrDefault(Object key, ClassInfo fallback) {
            ClassInfo c = get(key);
            return c != null ? c : fallback;
        }

        @Override
        public boolean containsKey(Object key) {
            asked("peer", key);
            return all.containsKey(key);
        }

        /** Says nothing about the set: a caller only skips its lookups for an empty map. */
        @Override
        public boolean isEmpty() {
            return false;
        }

        @Override
        public Set<String> keySet() {
            return new AbstractSet<>() {
                @Override
                public boolean contains(Object o) {
                    return containsKey(o);
                }

                @Override
                public Iterator<String> iterator() {
                    return entrySet().stream().map(Entry::getKey).iterator();
                }

                @Override
                public int size() {
                    return entrySet().size();
                }
            };
        }

        @Override
        public Set<Entry<String, ClassInfo>> entrySet() {
            TranslationDeps.readWhole("the other mods' classes walked");
            return all.entrySet();
        }
    }
}
