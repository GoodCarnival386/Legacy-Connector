package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * A mod's jar names a game member by its id ({@code field_150604_aj}); the loader gives it the readable name of the version's table
 * ({@code topBlockMetadata}) wherever the table has one. A shim member that carries the id is then out of the mod's reach: a method becomes an
 * empty stub, and a field is worse, because the build declares the readable one beside it, so the mod writes one field and the layer reads the other.
 */
class ShimReadableNamesTest {
    @ParameterizedTest
    @EnumSource(value = LegacyVersion.class, names = {"V1_7_10", "V1_12_2"})
    void noShimMemberHidesBehindItsId(LegacyVersion version) throws Exception {
        McpMappings mcp = McpMappings.forVersion(version);
        assertTrue(mcp.size() > 10000, "the name tables are on the class path");
        String prefix = version == LegacyVersion.V1_7_10 ? "legacyconnector/v1_7_10/" : "legacyconnector/v1_12_2/";
        String block = prefix + "net/minecraft/block/Block.class";
        Path file = Path.of(ShimReadableNamesTest.class.getClassLoader().getResource(block).toURI());
        Path root = file;
        for (int i = block.split("/").length; i > 0; i--) root = root.getParent();
        Map<String, ClassNode> classes = new HashMap<>();
        List<Path> files;
        try (var walk = Files.walk(root.resolve(prefix))) {
            files = walk.filter(p -> p.toString().endsWith(".class")).toList();
        }
        for (Path p : files) {
            ClassNode node = new ClassNode();
            new ClassReader(Files.readAllBytes(p)).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            classes.put(node.name, node);
        }
        assertTrue(classes.size() > 1000, "found only " + classes.size() + " shim classes");
        var hidden = new TreeSet<String>();
        for (ClassNode c : classes.values()) {
            for (var f : c.fields) {
                if (!mcp.field(f.name).equals(f.name)) hidden.add(c.name + "." + f.name + " is " + mcp.field(f.name));
            }
            for (var m : c.methods) {
                String readable = mcp.method(m.name);
                if (!readable.equals(m.name) && (m.access & Opcodes.ACC_SYNTHETIC) == 0 && !has(classes, c.name, readable, m.desc)) {
                    hidden.add(c.name + "." + m.name + m.desc + " is " + readable);
                }
            }
        }
        assertEquals("", String.join("\n", hidden));
    }

    private static boolean has(Map<String, ClassNode> classes, String owner, String name, String desc) {
        ClassNode c = owner == null ? null : classes.get(owner);
        if (c == null) return false;
        for (var m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true;
        List<String> above = new ArrayList<>(c.interfaces);
        above.add(c.superName);
        for (String s : above) if (has(classes, s, name, desc)) return true;
        return false;
    }
}
