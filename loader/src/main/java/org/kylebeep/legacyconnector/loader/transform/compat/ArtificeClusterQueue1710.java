package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD-SPECIFIC FIX (Artifice for 1.7.10: its queue of rock and ore clusters), kept isolated so it is easy to remove. Every cluster its generators make goes into a list per
 * dimension that is never emptied: the tick handler works on the first one only, and takes it out when it has no chunks left, but a cluster never
 * gives up a chunk. The ones behind it are never looked at, here as in 1.7.10, and a flight over new land kept hundreds of thousands of them. One that
 * would stand behind another is not kept. The first one, and all blocks the mod places, stay as they are.
 */
public final class ArtificeClusterQueue1710 {
    private static final String HANDLER = "shukaro/artifice/event/ArtificeTickHandler";
    private static final String QUEUE = "(ILshukaro/artifice/world/ISuspendableGen;)V";
    private static final String DEQUE = "java/util/ArrayDeque";
    static final String ADD = "legacyconnector$addFirst";

    private ArtificeClusterQueue1710() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10 || !node.name.equals(HANDLER)) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("queueGeneration") || !m.desc.equals(QUEUE)) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof MethodInsnNode c && c.owner.equals(DEQUE) && c.name.equals("add") && c.desc.equals("(Ljava/lang/Object;)Z")) {
                    m.instructions.set(c, new MethodInsnNode(Opcodes.INVOKESTATIC, HANDLER, ADD, "(L" + DEQUE + ";Ljava/lang/Object;)Z", false));
                    changed++;
                }
            }
        }
        if (changed > 0) node.methods.add(addFirst());
        return changed;
    }

    /** {@code return queue.isEmpty() && queue.add(cluster);} */
    private static MethodNode addFirst() {
        var m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, ADD, "(L" + DEQUE + ";Ljava/lang/Object;)Z", null, null);
        var add = new LabelNode();
        InsnList code = m.instructions;
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, DEQUE, "isEmpty", "()Z", false));
        code.add(new JumpInsnNode(Opcodes.IFNE, add));
        code.add(new InsnNode(Opcodes.ICONST_0));
        code.add(new InsnNode(Opcodes.IRETURN));
        code.add(add);
        code.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new VarInsnNode(Opcodes.ALOAD, 1));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, DEQUE, "add", "(Ljava/lang/Object;)Z", false));
        code.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        return m;
    }
}
