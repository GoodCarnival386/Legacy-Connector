package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A transformer's lookup table filled by a static initialiser of the mod (Immibis Core's traits) is found from what the transformer reads. */
class CoremodTransformerLookupsTest {
    @TempDir
    Path dir;

    public static final class Table {
        public static final Map<Class<?>, Class<?>> KNOWN = new HashMap<>();
        public static final Map<Class<?>, Class<?>> OTHER = new HashMap<>();
    }

    public static final class Mod {
        static {
            Table.KNOWN.put(CharSequence.class, String.class);
            Table.OTHER.put(Number.class, Integer.class);
        }
    }

    public static final class Choosing {
        static String getString(String name, String def) {
            return def;
        }

        private static void choose() {
            String system = getString("system", "rf");
            System.out.println("chosen: " + system);
            if (system.equalsIgnoreCase("eu")) Table.KNOWN.put(Appendable.class, StringBuilder.class);
            else if (system.equalsIgnoreCase("rf")) Table.KNOWN.put(Appendable.class, StringBuffer.class);
            else throw new RuntimeException("no such system: " + system);
        }
    }

    public static final class Transformer {
        public Object lookUp(Object key) {
            return Table.KNOWN.get(key);
        }
    }

    private static byte[] bytes(Class<?> c) throws Exception {
        try (var in = c.getClassLoader().getResourceAsStream(c.getName().replace('.', '/') + ".class")) {
            return in.readAllBytes();
        }
    }

    @Test
    void onlyThePutsIntoWhatTheTransformerReads() throws Exception {
        Path jar = dir.resolve("mod.jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (Class<?> c : List.of(Table.class, Mod.class, Choosing.class, Transformer.class)) {
                zip.putNextEntry(new ZipEntry(c.getName().replace('.', '/') + ".class"));
                zip.write(bytes(c));
            }
        }
        Set<String> read = LegacyCoreModTransformers.mapFieldsRead(bytes(Transformer.class));
        assertEquals(Set.of(Table.class.getName().replace('.', '/') + ":KNOWN"), read);
        List<String[]> puts = LegacyCoreModTransformers.staticPuts(jar, read);
        assertEquals(1, puts.size());
        assertEquals(List.of(Table.class.getName(), "KNOWN", CharSequence.class.getName(), String.class.getName()), List.of(puts.get(0)));
        // the branch a fresh configuration takes, and no other
        List<String[]> chosen = ChosenPuts.of(jar, read, Set.of());
        assertEquals(1, chosen.size());
        assertEquals(List.of(Table.class.getName(), "KNOWN", Appendable.class.getName(), StringBuffer.class.getName()), List.of(chosen.get(0)));
    }
}
