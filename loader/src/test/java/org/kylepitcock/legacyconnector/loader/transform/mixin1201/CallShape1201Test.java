package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A @WrapOperation of 1.19.2's font.drawShadow(poseStack, ...) gets a wrapper of 1.21.1's graphics.drawString(font, ...). */
class CallShape1201Test {
    private static final String OLD = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/util/FormattedCharSequence;FFI)I";

    @Test
    void wrapOperationOfDrawShadowFollowsDrawString() {
        CallShape1201.Row row = TargetRemap.callShape("net/minecraft/client/gui/Font", "drawShadow", OLD);
        assertNotNull(row);
        ClassNode node = new ClassNode();
        node.name = "mod/ChatMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "drawItems",
                "(Lnet/minecraft/client/gui/Font;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/util/FormattedCharSequence;FFILcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)I", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/client/gui/Font;drawShadow" + OLD));
        AnnotationNode wrap = new AnnotationNode(CallShape1201.WRAP_OPERATION);
        wrap.values = new ArrayList<>(List.of("method", List.of("render"), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(h);
        assertTrue(CallShape1201.wrap(node, h, wrap, "net/minecraft/client/gui/Font", OLD, row));
        assertFalse(h.visibleAnnotations.contains(wrap));
        MethodNode w = node.methods.get(1);
        assertEquals("(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIILcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)I", w.desc);
        assertTrue(w.visibleAnnotations.contains(wrap));
        assertEquals("Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I", at.values.get(3));
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
        assertEquals(List.of("pose", "toFloat", "toFloat", "drawShadow", "drawItems"), calls);
    }

    @Test
    void wrapWithConditionOfTheHandDrawWithAPoseStackFollowsTheNewCall() {
        // 1.20.1 renderItemInHand(poseStack, camera, partialTick); 1.21.1 renderItemInHand(camera, partialTick, projection): the handler answers whether it draws
        String old = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Camera;F)V";
        CallShape1201.Row row = TargetRemap.callShape("net/minecraft/client/renderer/GameRenderer", "renderItemInHand", old);
        assertNotNull(row);
        ClassNode node = new ClassNode();
        node.name = "mod/GameRendererMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "drawHand",
                "(Lnet/minecraft/client/renderer/GameRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Camera;F)Z", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand" + old));
        AnnotationNode wrap = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/WrapWithCondition;");
        wrap.values = new ArrayList<>(List.of("method", List.of("renderLevel"), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(h);
        assertTrue(CallShape1201.wrap(node, h, wrap, "net/minecraft/client/renderer/GameRenderer", old, row));
        MethodNode w = node.methods.get(1);
        assertEquals("(Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/Camera;FLorg/joml/Matrix4f;)Z", w.desc);
        assertTrue(w.visibleAnnotations.contains(wrap));
        assertEquals("Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/Camera;FLorg/joml/Matrix4f;)V", at.values.get(3));
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
        assertEquals(List.of("freshPoseStack", "drawHand"), calls);
        assertEquals(Opcodes.IRETURN, w.instructions.getLast().getOpcode());
    }

    @Test
    void wrapWithConditionOfACallReturningAValueIsLeftAlone() {
        // a condition can only skip a call that returns nothing
        CallShape1201.Row row = TargetRemap.callShape("net/minecraft/client/gui/Font", "drawShadow", OLD);
        ClassNode node = new ClassNode();
        node.name = "mod/ChatMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "skip",
                "(Lnet/minecraft/client/gui/Font;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/util/FormattedCharSequence;FFI)Z", null, null);
        AnnotationNode wrap = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;");
        wrap.values = new ArrayList<>(List.of("method", List.of("render")));
        h.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(h);
        assertFalse(CallShape1201.wrap(node, h, wrap, "net/minecraft/client/gui/Font", OLD, row));
    }
}
