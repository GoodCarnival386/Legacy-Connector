package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Create 0.3 (1.16.5): {@code ChunkUtil.init()} replaces vanilla's {@code ChunkStatus.FULL} with a status of its own built from 1.16's
 * {@code ChunkStatus.GenerationTask}/{@code LoadingTask} (for the {@code /create chunk} command). 1.21.1's chunk statuses have no such tasks, so the call
 * threw, and it is the first statement of Create's common setup: the work queued after it (the rest of the mod's setup) never ran. The method does
 * nothing here; only the chunk command's unload feature is missing. Mod-specific (no generic rule can tell this engine hack from a real failure);
 * remove when the layer can host it.
 */
public final class CreateChunkUtil1165 implements Opcodes {
    public static final String CHUNK_UTIL = "com/simibubi/create/foundation/command/ChunkUtil";

    private CreateChunkUtil1165() {}

    public static int apply(ClassNode node) {
        if (!CHUNK_UTIL.equals(node.name)) return 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("init") || !m.desc.equals("()V") || (m.access & (ACC_STATIC | ACC_ABSTRACT)) != 0) continue;
            InsnList body = new InsnList();
            body.add(new InsnNode(RETURN));
            m.instructions = body;
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.maxStack = 0;
            m.maxLocals = 1;
            return 1;
        }
        return 0;
    }
}
