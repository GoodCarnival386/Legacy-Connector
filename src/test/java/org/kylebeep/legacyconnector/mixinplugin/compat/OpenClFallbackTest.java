package org.kylebeep.legacyconnector.mixinplugin.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class OpenClFallbackTest {
    private static ClassNode reading(String owner, String option) {
        ClassNode c = new ClassNode();
        c.name = "net/minecraft/server/level/ChunkMap";
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "handler$abc004$some_mod$postInit", "()Z", null, null);
        m.visitFieldInsn(Opcodes.GETSTATIC, owner, option, "Z");
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 1);
        c.methods.add(m);
        return c;
    }

    @Test
    void theModulesReadAsksForTheOldGroundWhateverItsMethodIsCalled() {
        ClassNode c = reading("com/ishland/c2me/opts/accel/opencl/common/Config", "allowIncompatibilityFallback");
        assertEquals(1, OpenClFallback.ask(c));
        MethodNode m = c.methods.get(0);
        assertEquals("mayLeaveToProcessor", ((MethodInsnNode) m.instructions.get(2)).name);
        assertEquals(Opcodes.IRETURN, m.instructions.get(3).getOpcode());
        assertEquals(2, m.maxStack);
    }

    @Test
    void otherOptionsAndAClassWithoutTheModuleStayAsTheyAre() {
        ClassNode c = reading("com/ishland/c2me/opts/accel/opencl/common/Config", "somethingElse");
        assertEquals(0, OpenClFallback.ask(c));
        assertEquals(2, c.methods.get(0).instructions.size());
    }
}
