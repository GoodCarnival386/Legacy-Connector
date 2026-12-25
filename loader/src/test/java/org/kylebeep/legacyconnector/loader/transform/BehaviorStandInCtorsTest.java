package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * A stand-in for a behaviour class 1.21.1 lacks or turned into a factory must have every constructor the old class had: a mod calls whichever it was
 * written with, and a missing one is a NoSuchMethodError when the mob is made. The old constructors are read from the Mojang mappings the build fetches
 * (never committed).
 */
class BehaviorStandInCtorsTest {
    private static final Path MAPPINGS = Path.of("build", "mojang-mappings");
    private static final Path CLASSES = Path.of("..", "build", "classes", "java", "main");
    private static final Path FORWARD = Path.of("src", "main", "resources", "legacyconnector", "forward");
    private static final String BEHAVIOR = "net/minecraft/world/entity/ai/behavior/";
    private static final Map<String, String> PRIMITIVES = Map.of("int", "I", "float", "F", "boolean", "Z", "long", "J", "double", "D", "byte", "B",
            "short", "S", "char", "C");

    @Test
    void standInsHaveEveryOldConstructor() throws IOException {
        List<String> versions = List.of("1.16.5", "1.17.1", "1.18.2", "1.19.2");
        assumeTrue(versions.stream().allMatch(v -> Files.isRegularFile(MAPPINGS.resolve(v + "-client.txt"))), "no fetched Mojang mappings");
        assumeTrue(Files.isDirectory(CLASSES), "no compiled runtime classes");
        Map<String, String> renames = new HashMap<>();
        try (Stream<Path> stages = Files.list(FORWARD)) {
            for (Path stage : stages.sorted().toList()) {
                Path table = stage.resolve("mc-classes.tsv");
                if (!Files.isRegularFile(table)) continue;
                for (String line : Files.readAllLines(table, StandardCharsets.UTF_8)) {
                    String[] p = line.split("\t");
                    if (p.length > 1 && !line.startsWith("#")) renames.putIfAbsent(p[0], p[1]);
                }
            }
        }
        Map<String, String> standIns = new HashMap<>(Mc1201Migration.FORMER_BEHAVIORS);
        renames.forEach((old, now) -> {
            if (old.startsWith(BEHAVIOR) && !old.contains("$") && now.startsWith("org/kylebeep/")) standIns.put(old, now);
        });
        List<String> missing = new ArrayList<>();
        int checked = 0;
        for (String version : versions) {
            String owner = null;
            for (String line : Files.readAllLines(MAPPINGS.resolve(version + "-client.txt"), StandardCharsets.UTF_8)) {
                if (!line.startsWith(" ")) {
                    owner = line.substring(0, Math.max(0, line.indexOf(" -> "))).replace('.', '/');
                    continue;
                }
                String standIn = standIns.get(owner);
                int at = line.indexOf(" <init>(");
                if (standIn == null || at < 0) continue;
                String arguments = line.substring(at + 8, line.indexOf(')', at));
                StringBuilder desc = new StringBuilder("(");
                boolean synthetic = false;
                for (String type : arguments.isEmpty() ? new String[0] : arguments.split(",")) {
                    if (type.matches(".*\\$\\d+")) synthetic = true;
                    desc.append(descriptor(type, renames));
                }
                // private in the old class (its codec's own; the mappings do not say which members are): no mod could call it
                if (synthetic || owner.endsWith("/WeightedList") && !arguments.isEmpty()) continue;
                String wanted = desc.append(")V").toString();
                checked++;
                if (!constructors(standIn).contains(wanted)) missing.add(version + " " + standIn.substring(standIn.lastIndexOf('/') + 1) + wanted);
            }
        }
        assertTrue(checked > 20, "old constructors read: " + checked);
        assertFalse(!missing.isEmpty(), "stand-ins without a constructor of the old class:\n" + String.join("\n", missing));
    }

    private static String descriptor(String type, Map<String, String> renames) {
        if (type.endsWith("[]")) return "[" + descriptor(type.substring(0, type.length() - 2), renames);
        if (PRIMITIVES.containsKey(type)) return PRIMITIVES.get(type);
        String name = type.replace('.', '/');
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (renames.containsKey(name) && seen.add(name)) name = renames.get(name);
        return "L" + name + ";";
    }

    private static List<String> constructors(String name) throws IOException {
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(CLASSES.resolve(name + ".class"))).accept(node, ClassReader.SKIP_CODE);
        return node.methods.stream().filter(m -> m.name.equals("<init>") && (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0)
                .map(m -> m.desc).toList();
    }
}
