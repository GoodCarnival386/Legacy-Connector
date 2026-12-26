package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class StaticTargets1201Test implements Opcodes {
    private static MethodNode handler(int read) {
        MethodNode m = new MethodNode(ACC_PRIVATE, "h", "(I)V", null, null);
        m.instructions.add(new VarInsnNode(read == 0 ? ALOAD : ILOAD, read));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        return m;
    }

    @Test
    void aHandlerWithoutThisBecomesStatic() {
        MethodNode m = handler(1);
        assertTrue(StaticTargets1201.makeStatic(m));
        assertEquals(ACC_PRIVATE | ACC_STATIC, m.access);
        assertEquals(0, ((VarInsnNode) m.instructions.getFirst()).var);
    }

    @Test
    void aHandlerThatUsesItsObjectCannot() {
        MethodNode m = handler(0);
        assertFalse(StaticTargets1201.makeStatic(m));
        assertEquals(ACC_PRIVATE, m.access);
    }
}
