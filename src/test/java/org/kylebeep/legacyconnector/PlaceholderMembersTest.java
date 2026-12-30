package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Members of the old game that mods use and the shim once lacked: the loader then made them up as empty members, so the mod loaded and its call did
 * nothing. Each one in the list (placeholder-members.tsv: version, class, member) must be in the shim, and a method must do something, or its line says why
 * the empty body is right.
 */
class PlaceholderMembersTest {
    private static final Map<String, ClassNode> READ = new HashMap<>();

    @Test
    void everyListedMemberIsInTheShim() throws IOException {
        List<String> missing = new ArrayList<>(), empty = new ArrayList<>();
        int members = 0;
        for (String line : lines()) {
            String[] row = line.split("\t");
            members++;
            String type = "legacyconnector/v" + row[0].replace('.', '_') + "/" + row[1];
            int bracket = row[2].indexOf('(');
            if (bracket < 0) {
                if (!field(type, row[2]) && !named(type, row[2])) missing.add(line);
                continue;
            }
            String name = row[2].substring(0, bracket), args = row[2].substring(bracket);
            List<MethodNode> found = new ArrayList<>();
            methods(type, name, args, found);
            if (found.isEmpty()) missing.add(line);
            else if (row.length < 4 && found.stream().allMatch(PlaceholderMembersTest::doesNothing)) empty.add(line);
        }
        assertTrue(members > 700, "the list was read: " + members);
        assertEquals("", String.join("\n", missing), "not in the shim: mods get a made-up empty member");
        assertEquals("", String.join("\n", empty), "in the shim, but it does nothing and the list does not say why");
    }

    /** The check itself sees both faults. */
    @Test
    void aMissingAndAnEmptyMemberAreSeen() throws IOException {
        String type = "legacyconnector/v1_7_10/net/minecraft/client/renderer/RenderGlobal";
        assertTrue(!field(type, "noSuchField"));
        List<MethodNode> found = new ArrayList<>();
        methods(type, "noSuchMethod", "(...)", found);
        assertTrue(found.isEmpty());
        MethodNode constant = new MethodNode(Opcodes.ACC_PUBLIC, "m", "()Z", null, null);
        constant.visitInsn(Opcodes.ICONST_0);
        constant.visitInsn(Opcodes.IRETURN);
        assertTrue(doesNothing(constant));
        methods(type, "renderClouds", "(F)V", found);
        assertEquals(1, found.size());
        assertTrue(!doesNothing(found.getFirst()));
    }

    private static List<String> lines() throws IOException {
        try (InputStream in = PlaceholderMembersTest.class.getResourceAsStream("/placeholder-members.tsv")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank() && !l.startsWith("#")).toList();
        }
    }

    private static ClassNode read(String type) throws IOException {
        if (READ.containsKey(type)) return READ.get(type);
        ClassNode node = null;
        try (InputStream in = PlaceholderMembersTest.class.getClassLoader().getResourceAsStream(type + ".class")) {
            if (in != null) new ClassReader(in).accept(node = new ClassNode(), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        READ.put(type, node);
        return node;
    }

    /** A field, or the accessor that stands for one ({@code mcc$get$}), here or in a shim class above. */
    private static boolean field(String type, String name) throws IOException {
        ClassNode node = type == null || !type.startsWith("legacyconnector/") ? null : read(type);
        if (node == null) return false;
        if (node.fields.stream().anyMatch(f -> f.name.equals(name)) || node.methods.stream().anyMatch(m -> m.name.equals("mcc$get$" + name))) return true;
        for (String above : node.interfaces) if (field(above, name)) return true;
        return field(node.superName, name);
    }

    /** A method of that name, whatever its parameters (the list names some rows without them). */
    private static boolean named(String type, String name) throws IOException {
        List<MethodNode> found = new ArrayList<>();
        methods(type, name, "(...)", found);
        return !found.isEmpty();
    }

    private static void methods(String type, String name, String args, List<MethodNode> out) throws IOException {
        ClassNode node = type == null || !type.startsWith("legacyconnector/") ? null : read(type);
        if (node == null) return;
        for (MethodNode m : node.methods) if (m.name.equals(name) && (args.startsWith("(...)") || shown(m.desc).equals(args))) out.add(m);
        if (!out.isEmpty() || name.equals("<init>")) return;
        methods(node.superName, name, args, out);
        for (String above : node.interfaces) methods(above, name, args, out);
    }

    /** A descriptor as the list writes it: the classes by their short names. */
    private static String shown(String desc) {
        StringBuilder out = new StringBuilder("(");
        for (Type t : Type.getArgumentTypes(desc)) out.append(shown(t));
        return out.append(')').append(shown(Type.getReturnType(desc))).toString();
    }

    private static String shown(Type t) {
        return switch (t.getSort()) {
            case Type.ARRAY -> "[".repeat(t.getDimensions()) + shown(t.getElementType());
            case Type.OBJECT -> t.getInternalName().substring(t.getInternalName().lastIndexOf('/') + 1);
            default -> t.getDescriptor();
        };
    }

    /** Whether the body only returns, or returns a constant: what a made-up member did. */
    private static boolean doesNothing(MethodNode m) {
        if ((m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) return false;
        for (AbstractInsnNode at = m.instructions.getFirst(); at != null; at = at.getNext()) {
            int op = at.getOpcode();
            if (op < 0 || op >= Opcodes.ACONST_NULL && op <= Opcodes.LDC || op >= Opcodes.IRETURN && op <= Opcodes.RETURN) continue;
            return false;
        }
        return true;
    }
}
