package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * MOD-SPECIFIC FIX (GTNHLib, 1.7.10), kept isolated so it is easy to remove. Its {@code TessellatorManager} keeps the thread that loads the class as "the
 * main thread" and refuses to give a Tessellator to any other. 1.7.10 loaded mods on the thread that draws; today's game loads them on worker threads, so
 * the class could take one of those for it and refuse the thread that draws. It asks the layer for that thread instead; the check itself stays.
 */
public final class GtnhlibMainThread1710 {
    private static final String MANAGER = "com/gtnewhorizon/gtnhlib/client/renderer/TessellatorManager";
    private static final String HOOKS = "org/kylebeep/legacyconnector/compat/gtnhlib/MeshTessellator";

    private GtnhlibMainThread1710() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10 || !node.name.equals(MANAGER)) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof MethodInsnNode c && c.owner.equals("java/lang/Thread") && c.name.equals("currentThread")) {
                    m.instructions.set(c, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "drawingThread", "()Ljava/lang/Thread;", false));
                    changed++;
                }
            }
        }
        return changed;
    }
}
