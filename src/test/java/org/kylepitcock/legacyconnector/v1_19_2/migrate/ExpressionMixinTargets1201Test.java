package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Every {@code expr<p>=} flag of an M row of mixin-targets.tsv against the 1.21.1 bytecode: the new method makes the named call (or object) at least
 * {@code ordinal + 1} times, and its value has the type of old parameter {@code p}, so a {@code @ModifyVariable} of that parameter converted to a
 * {@code @ModifyExpressionValue} of it finds its point and keeps its handler's shape.
 */
class ExpressionMixinTargets1201Test {
    @Test
    void eachExpressionIsInTheNewMethodWithTheOldParametersType() throws Exception {
        int checked = 0;
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"))) {
            if (!l.startsWith("M\t")) continue;
            String[] row = l.split("\t", -1);
            if (row.length < 8 || row[7].isBlank()) continue;
            for (String flag : row[7].split(",")) {
                if (!flag.startsWith("expr")) continue;
                int eq = flag.indexOf('=');
                int p = Integer.parseInt(flag.substring(4, eq));
                String[] parts = flag.substring(eq + 1).split("@", -1);
                assertEquals(3, parts.length, flag);
                Type oldType = Type.getArgumentTypes(row[3])[p];
                Type valueType = parts[0].equals("NEW") ? Type.getObjectType(parts[1]) : Type.getReturnType(parts[1].substring(parts[1].indexOf('(')));
                assertEquals(oldType, valueType, row[1] + "." + row[2] + " " + flag);
                MethodNode m = method(row[1], row[2], row[4]);
                int found = 0;
                for (AbstractInsnNode insn : m.instructions) {
                    if (parts[0].equals("NEW") ? insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(parts[1])
                            : insn instanceof MethodInsnNode mi && ("L" + mi.owner + ";" + mi.name + mi.desc).equals(parts[1])) found++;
                }
                assertTrue(found > Integer.parseInt(parts[2]), row[1] + "." + row[2] + " has " + found + " of " + parts[1]);
                checked++;
            }
        }
        assertFalse(checked == 0, "no expr flags");
    }

    private static MethodNode method(String owner, String name, String desc) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = ExpressionMixinTargets1201Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
            assertNotNull(in, owner);
            new ClassReader(in).accept(node, 0);
        }
        List<MethodNode> found = new ArrayList<>();
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) found.add(m);
        assertEquals(1, found.size(), owner + "." + name + desc);
        return found.get(0);
    }
}
