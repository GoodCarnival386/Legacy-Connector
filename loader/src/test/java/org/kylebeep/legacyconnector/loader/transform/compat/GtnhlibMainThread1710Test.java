package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The thread the class keeps at its start is the one that draws; its check of the calling thread stays the calling thread. */
class GtnhlibMainThread1710Test implements Opcodes {
    private static final String MANAGER = "com/gtnewhorizon/gtnhlib/client/renderer/TessellatorManager";

    private static ClassNode node(String name) {
        ClassNode node = new ClassNode();
        node.visit(V1_8, ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String m : new String[] {"<clinit>", "isOnMainThread"}) {
            MethodNode method = new MethodNode(ACC_STATIC, m, "()V", null, null);
            method.visitMethodInsn(INVOKESTATIC, "java/lang/Thread", "currentThread", "()Ljava/lang/Thread;", false);
            node.methods.add(method);
        }
        return node;
    }

    private static String call(ClassNode node, int method) {
        return ((MethodInsnNode) node.methods.get(method).instructions.getFirst()).name;
    }

    @Test
    void onlyTheThreadKeptAtTheStartIsAskedFor() {
        ClassNode node = node(MANAGER);
        assertEquals(1, GtnhlibMainThread1710.apply(node, LegacyVersion.V1_7_10));
        assertEquals("drawingThread", call(node, 0));
        assertEquals("currentThread", call(node, 1));
    }

    @Test
    void otherClassesAndVersionsStay() {
        assertEquals(0, GtnhlibMainThread1710.apply(node("some/mod/TessellatorManager"), LegacyVersion.V1_7_10));
        assertEquals(0, GtnhlibMainThread1710.apply(node(MANAGER), LegacyVersion.V1_12_2));
    }
}
