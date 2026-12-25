package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

class RedPowerAlloysTest implements Opcodes {
    private static final String STACK = "legacyconnector/v1_7_10/net/minecraft/item/ItemStack";

    private static ClassNode lib(String name) {
        ClassNode c = new ClassNode();
        c.visit(V1_6, ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String method : new String[] {"getAlloyResult", "other"}) {
            var m = c.visitMethod(ACC_PUBLIC | ACC_STATIC, method, "(L" + STACK + ";L" + STACK + ";)Z", null, null);
            m.visitVarInsn(ALOAD, 0);
            m.visitVarInsn(ALOAD, 1);
            m.visitMethodInsn(INVOKEVIRTUAL, STACK, "mcc$mergesWith", "(L" + STACK + ";)Z", false);
            m.visitInsn(IRETURN);
        }
        return c;
    }

    @Test
    void theFurnacesComparisonGoesToTheRuntime() {
        ClassNode c = lib("eloraam/core/CraftLib");
        assertEquals(1, RedPowerAlloys.apply(c));
        var call = (MethodInsnNode) c.methods.get(0).instructions.get(2);
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals("sameMetal", call.name);
        assertEquals("(L" + STACK + ";L" + STACK + ";)Z", call.desc);
        assertEquals(0, RedPowerAlloys.apply(lib("com/eloraam/redpower/core/CraftLib")), "1.4.7 asks the ore dictionary itself");
    }
}
