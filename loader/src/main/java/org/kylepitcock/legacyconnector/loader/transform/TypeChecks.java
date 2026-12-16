package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * {@code instanceof} tests of a class a forward stage folded into a wider one ({@code mc-instanceof.tsv}: the class as the jar names it after the class
 * renames, helper class, static method taking {@code Object} and returning {@code boolean}). 1.20 removed {@code PackMetadataSectionSerializer}: the
 * pack section's serializer is {@code PackMetadataSection.TYPE}, a {@code MetadataSectionType} like every other section's. A 1.19.2 pack that answers
 * {@code getMetadataSection} with its pack info when the serializer is a {@code PackMetadataSectionSerializer} would, renamed, answer every section with
 * it (the resource manager's filter section among them); the helper asks the 1.19.2 question instead. A row is safe only when the class did not exist in the
 * source version, so every test of it in the jar came from the renamed class.
 */
final class TypeChecks {
    private static final String FILE = "mc-instanceof.tsv";
    private static final String DESC = "(Ljava/lang/Object;)Z";
    private static final Map<String, Map<String, String[]>> BY_SOURCE = new ConcurrentHashMap<>();

    private TypeChecks() {}

    /** Class -> {helper owner, method}, for the stages on the way from {@code source} to the host. */
    static Map<String, String[]> of(String source) {
        return BY_SOURCE.computeIfAbsent(source, TypeChecks::read);
    }

    private static Map<String, String[]> read(String s) {
        Map<String, String[]> out = new LinkedHashMap<>();
        for (ForwardStage stage : ForwardStage.chainFrom(s)) {
            try (InputStream in = stage.open(FILE)) {
                if (in == null) continue;
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    if (l.isBlank() || l.startsWith("#")) continue;
                    String[] c = l.split("\t");
                    if (c.length < 3) throw new IllegalStateException("Bad row in " + stage.resource(FILE) + ": " + l);
                    out.put(c[0].strip(), new String[] {c[1].strip(), c[2].strip()});
                }
            } catch (IOException e) {
                throw new IllegalStateException("Corrupt table " + stage.resource(FILE), e);
            }
        }
        return Map.copyOf(out);
    }

    static int apply(ClassNode node, String source) {
        return apply(node, of(source));
    }

    static int apply(ClassNode node, Map<String, String[]> checks) {
        if (checks.isEmpty()) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn.getOpcode() != Opcodes.INSTANCEOF) continue;
                String[] helper = checks.get(((TypeInsnNode) insn).desc);
                if (helper == null) continue;
                m.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, helper[0], helper[1], DESC, false));
                changed++;
            }
        }
        return changed;
    }
}
