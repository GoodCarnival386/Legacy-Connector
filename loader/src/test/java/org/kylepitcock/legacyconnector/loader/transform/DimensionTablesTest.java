package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** The client-side dimension table of 1.0 and 1.1 mods: the entry goes to the server's registry too, the portal to the server. */
class DimensionTablesTest {
    private static byte[] table(boolean withProviderMap) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "DimensionBase", null, "java/lang/Object", null);
        if (withProviderMap) cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "providerMap", "Ljava/util/HashMap;", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PUBLIC, "number", "I", null, null).visitEnd();
        cw.visitField(Opcodes.ACC_PUBLIC, "worldProvider", "Ljava/lang/Class;", null, null).visitEnd();
        MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(ILjava/lang/Class;Ljava/lang/Class;)V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor use = cw.visitMethod(0, "usePortal", "()V", null, null);
        use.visitCode();
        use.visitMethodInsn(Opcodes.INVOKESTATIC, "ModLoader", "getMinecraftInstance", "()Lnet/minecraft/client/Minecraft;", false);
        use.visitInsn(Opcodes.POP);
        use.visitInsn(Opcodes.RETURN);
        use.visitMaxs(0, 0);
        use.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> calls(ClassNode node, String method) {
        return node.methods.stream().filter(m -> m.name.equals(method)).flatMap(m -> java.util.Arrays.stream(m.instructions.toArray()))
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).map(m -> m.owner + "." + m.name).toList();
    }

    @Test
    void theEntryAndThePortalReachTheServer() {
        byte[] patched = DimensionTables.patch(table(true));
        assertNotNull(patched);
        ClassNode node = new ClassNode();
        new ClassReader(patched).accept(node, 0);
        assertEquals(List.of("java/lang/Object.<init>", DimensionTables.RUNTIME + ".register"), calls(node, "<init>"));
        assertEquals(List.of(DimensionTables.RUNTIME + ".use"), calls(node, "usePortal"));
    }

    @Test
    void anotherClassOfThatNameIsLeftAlone() {
        assertNull(DimensionTables.patch(table(false)));
    }
}
