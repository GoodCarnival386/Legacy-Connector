package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.transform.compat.Ic2UuNullRecipes;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

class Ic2UuNullRecipesTest {
    @Test
    void aNullOutputGoesBackToTheLoopHead() {
        ClassNode node = new ClassNode();
        node.name = "ic2/core/uu/RecipeUtil";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "convertOutputs", "(Ljava/util/Collection;)Ljava/util/List;", null, null);
        LabelNode head = new LabelNode();
        VarInsnNode store = new VarInsnNode(Opcodes.ASTORE, 3);
        m.instructions.add(head);
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "legacyconnector/v1_12_2/net/minecraft/item/ItemStack"));
        m.instructions.add(store);
        m.instructions.add(new JumpInsnNode(Opcodes.GOTO, head));
        node.methods.add(m);

        assertEquals(0, Ic2UuNullRecipes.apply(node, LegacyVersion.V1_7_10));
        assertEquals(1, Ic2UuNullRecipes.apply(node, LegacyVersion.V1_12_2));
        assertEquals(Opcodes.ALOAD, store.getNext().getOpcode());
        JumpInsnNode skip = (JumpInsnNode) store.getNext().getNext();
        assertEquals(Opcodes.IFNULL, skip.getOpcode());
        assertSame(head, skip.label);
    }
}
