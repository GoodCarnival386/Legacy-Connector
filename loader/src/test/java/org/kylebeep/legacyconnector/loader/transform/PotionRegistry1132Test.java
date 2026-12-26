package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The potion registry read by any old stage is the view that answers an unknown name with the default potion (1.21.1's own answers null). */
class PotionRegistry1132Test {
    @Test
    void everyStageReadsTheDefaultedView() {
        assertEquals(List.of("defaulted"), calls("1.13.2", "Lnet/minecraft/core/Registry;"));
        for (String source : new String[] {"1.14.4", "1.15.2", "1.16.5", "1.18.2", "1.19.2"})
            assertEquals(List.of("defaulted"), calls(source, "Lnet/minecraft/core/DefaultedRegistry;"), source);
    }

    private static List<String> calls(String source, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "potions", "()Ljava/lang/Object;", null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/core/Registry", "POTION", desc));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 1;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "test/Potions";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).name).toList();
    }
}
