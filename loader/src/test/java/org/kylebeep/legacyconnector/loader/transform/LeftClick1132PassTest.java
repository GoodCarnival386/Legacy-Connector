package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

class LeftClick1132PassTest {
    private static MethodNode handler(boolean subscribed) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "onClick",
                "(Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$LeftClickBlock;)V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        if (subscribed) method.visibleAnnotations = new java.util.ArrayList<>(List.of(new AnnotationNode("Lnet/neoforged/bus/api/SubscribeEvent;")));
        return method;
    }

    @Test
    void onlyASubscriberOfTheEventIsGuarded() {
        ClassNode node = new ClassNode();
        node.methods.add(handler(true));
        node.methods.add(handler(false));
        assertEquals(1, LeftClick1132Pass.apply(node));
        assertEquals(1, node.methods.get(1).instructions.size());
    }
}
