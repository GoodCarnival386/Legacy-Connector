package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Create's ChunkUtil.init() becomes an empty method; other classes and methods are untouched. */
class CreateChunkUtil1165Test implements Opcodes {
    private static ClassNode chunkUtil(String name) {
        ClassNode n = new ClassNode();
        n.name = name;
        MethodNode init = new MethodNode(ACC_PUBLIC, "init", "()V", null, null);
        init.instructions.add(new LdcInsnNode("full"));
        init.instructions.add(new InsnNode(POP));
        init.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        return n;
    }

    @Test
    void initDoesNothing() {
        ClassNode n = chunkUtil(CreateChunkUtil1165.CHUNK_UTIL);
        assertEquals(1, CreateChunkUtil1165.apply(n));
        assertEquals(1, n.methods.get(0).instructions.size());
        assertEquals(RETURN, n.methods.get(0).instructions.getFirst().getOpcode());
    }

    @Test
    void otherClassesAreLeftAlone() {
        ClassNode n = chunkUtil("other/ChunkUtil");
        assertEquals(0, CreateChunkUtil1165.apply(n));
        assertEquals(3, n.methods.get(0).instructions.size());
    }
}
