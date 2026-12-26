package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** A legacy listener of {@code AdvancementEvent} runs for the earned event only, and the guarded class still loads. */
class AdvancementEarned1165PassTest {
    private static final String EVENT = "net/neoforged/neoforge/event/entity/player/AdvancementEvent";

    @Test
    void guardsMethodsTakingTheEvent() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "t/Handler", null, "java/lang/Object", null);
        var mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "on", "(L" + EVENT + ";)V", null, null);
        mv.visitCode();
        Label loop = new Label(); // a jump target on the first instruction, with its frame
        mv.visitLabel(loop);
        mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitJumpInsn(Opcodes.IFNE, loop);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(1, 2);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(cw.toByteArray()).accept(node, 0);
        assertEquals(1, AdvancementEarned1165Pass.apply(node));
        assertEquals(EVENT + "$AdvancementEarnEvent",
                ((TypeInsnNode) java.util.Arrays.stream(node.methods.get(0).instructions.toArray()).filter(i -> i instanceof TypeInsnNode).findFirst().orElseThrow()).desc);
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        byte[] bytes = out.toByteArray();
        // the parameter class is not on this test's class path: the verifier only needs it for calls, which there are none of
        assertDoesNotThrow(() -> new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                Class<?> c = defineClass("t.Handler", bytes, 0, bytes.length);
                resolveClass(c);
                return c;
            }
        }.define().getDeclaredMethods());
    }
}
