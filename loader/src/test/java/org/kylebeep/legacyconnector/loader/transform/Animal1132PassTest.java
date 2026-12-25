package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class Animal1132PassTest {
    @Test
    void instanceofAsksAndCastsGo() {
        ClassNode node = new ClassNode();
        MethodNode method = new MethodNode(Opcodes.ACC_STATIC, "f", "(Ljava/lang/Object;)Z", null, null);
        method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, Animal1132Pass.MARKER));
        method.instructions.add(new TypeInsnNode(Opcodes.INSTANCEOF, Animal1132Pass.MARKER));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(method);

        assertEquals(2, Animal1132Pass.apply(node));
        assertEquals(2, method.instructions.size());
        assertEquals("isAnimal", ((MethodInsnNode) method.instructions.getFirst()).name);
    }
}
