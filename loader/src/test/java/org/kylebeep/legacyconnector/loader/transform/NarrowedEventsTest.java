package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** A legacy listener runs only for the events its old event class meant, and the guarded class still loads. */
class NarrowedEventsTest {
    private static List<String> guards(String eventClass) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "t/Handler", null, "java/lang/Object", null);
        var mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "on", "(L" + eventClass + ";)V", null, null);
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
        new ClassReader(cw.toByteArray()).accept(new NarrowedEvents(node), 0);
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        byte[] bytes = out.toByteArray();
        ClassLoader loader = new ClassLoader(NarrowedEventsTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                if (name.equals("t.Handler")) return defineClass(name, bytes, 0, bytes.length);
                throw new ClassNotFoundException(name);
            }
        };
        assertDoesNotThrow(() -> Class.forName("t.Handler", true, loader)); // initialising verifies the code
        return java.util.Arrays.stream(node.methods.get(0).instructions.toArray()).filter(i -> i instanceof TypeInsnNode)
                .map(i -> ((TypeInsnNode) i).desc.substring(((TypeInsnNode) i).desc.lastIndexOf('$') + 1)).toList();
    }

    @Test
    void anAdvancementListenerGetsEarnedAdvancementsOnly() {
        assertEquals(List.of("AdvancementEarnEvent"), guards("net/minecraftforge/event/entity/player/AdvancementEvent"));
    }

    @Test
    void anEnderTeleportListenerDoesNotHearCommands() {
        assertEquals(List.of("EnderEntity", "EnderPearl", "ChorusFruit"), guards("net/minecraftforge/event/entity/living/EnderTeleportEvent"));
        assertEquals(List.of(), guards("net/minecraftforge/event/entity/EntityTeleportEvent"));
    }
}
