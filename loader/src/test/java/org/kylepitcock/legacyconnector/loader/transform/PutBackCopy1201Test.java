package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A legacy armor-layer mixin carrying its own copy of the 1.19.2 {@code HumanoidArmorLayer.renderModel(pose, buffers, light, foil, model, r, g, b,
 * texture)}, a method the layer puts back (E row) with a mixin of its own: Mixin cannot attach a second plain method over it, so the copy gets a
 * name of its own and the mixin's calls follow it. A method 1.21.1 itself has is left alone.
 */
class PutBackCopy1201Test {
    private static final String LAYER = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
    private static final String DESC = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IZLnet/minecraft/client/model/Model;FFFLnet/minecraft/resources/ResourceLocation;)V";

    @Test
    void aCopyOfAPutBackMethodIsRenamedAndItsCallsFollow() {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/ArmorLayerMixin";
        MethodNode copy = new MethodNode(Opcodes.ACC_PUBLIC, "renderModel", DESC, null, null);
        copy.instructions.add(new InsnNode(Opcodes.RETURN));
        MethodNode caller = new MethodNode(Opcodes.ACC_PUBLIC, "draw", "()V", null, null);
        caller.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "renderModel", DESC, false));
        caller.instructions.add(new InsnNode(Opcodes.RETURN));
        // a method of the same name 1.21.1 declares (another descriptor) stays
        MethodNode modern = new MethodNode(Opcodes.ACC_PRIVATE, "renderGlint",
                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;)V", null, null);
        modern.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.addAll(List.of(copy, caller, modern));
        List<String> notes = new ArrayList<>();
        assertEquals(1, Mixin1201.renameOwnCopiesOfPutBacks(node, List.of(LAYER), notes));
        assertEquals("lc$own$renderModel", copy.name);
        assertEquals("lc$own$renderModel", ((MethodInsnNode) caller.instructions.getFirst()).name);
        assertEquals("renderGlint", modern.name);
        assertTrue(notes.get(0).contains("puts back"));
    }
}
