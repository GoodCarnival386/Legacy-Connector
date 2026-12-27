package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A coremod that gives {@code Type.getType} an internal name instead of a descriptor, which ASM 5 took. */
class CompatTypeTest {
    private static byte[] coremod(String method, String desc) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "my/Transformer", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_STATIC, "hooks", "()Lorg/objectweb/asm/Type;", null, null);
        m.visitCode();
        m.visitLdcInsn("my/Hooks");
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "org/objectweb/asm/Type", method, desc, false);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void anInternalNameIsTaken() {
        assertEquals("my/Hooks", CompatType.getType("my/Hooks").getInternalName());
        assertEquals(Type.getType("Lmy/Hooks;"), CompatType.getType("Lmy/Hooks;"));
        assertEquals(Type.INT_TYPE, CompatType.getType("I"));
        assertThrows(IllegalArgumentException.class, () -> Type.getType("my/Hooks"), "what the coremod met");
    }

    @Test
    void onlyThatCallIsRedirected() {
        ClassNode node = new ClassNode();
        new ClassReader(CompatType.apply(coremod("getType", "(Ljava/lang/String;)Lorg/objectweb/asm/Type;"))).accept(node, 0);
        assertEquals("org/kylebeep/legacyconnector/loader/transform/CompatType", ((MethodInsnNode) node.methods.get(0).instructions.get(1)).owner);
        byte[] other = coremod("getObjectType", "(Ljava/lang/String;)Lorg/objectweb/asm/Type;");
        assertSame(other, CompatType.apply(other));
    }
}
