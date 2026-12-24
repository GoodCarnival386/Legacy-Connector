package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge's {@code getStepHeight()} and its attribute are the layer's: calls, and the mixins that replace or hook the method. */
class StepHeightRows1201Test {
    private static final String FORGE = "net/neoforged/neoforge/common/extensions/IEntityExtension", STEP = "org/kylebeep/legacyconnector/v1_20_1/migrate/ForgeStepHeight1201";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/", ENTITY = "net/minecraft/world/entity/Entity";

    private static ClassNode mixin(MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.name = "test/StepMixin";
        node.superName = "java/lang/Object";
        node.access = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        AnnotationNode a = new AnnotationNode(MIXIN + "Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(FORGE)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(a));
        node.methods.add(m);
        return node;
    }

    private static MethodNode overwrite(String name) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, "()F", null, null);
        m.instructions.add(new InsnNode(FCONST_1));
        m.instructions.add(new InsnNode(FRETURN));
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(MIXIN + "Overwrite;")));
        return m;
    }

    @Test
    void aMixinThatReplacesForgesMethodReplacesTheLayers() {
        ClassNode node = mixin(overwrite("getStepHeight"));
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), FORGE));
        assertEquals(List.of(STEP), Mixin1201.targetsOf(node));
    }

    @Test
    void anotherOverwriteOfTheInterfaceStays() {
        ClassNode node = mixin(overwrite("getClassification"));
        assertNull(Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), FORGE));
        assertEquals(List.of(FORGE), Mixin1201.targetsOf(node));
    }

    @Test
    void aHookAtItsEndMoves() {
        MethodNode m = new MethodNode(ACC_PRIVATE, "hook", "(" + MIXIN + "injection/callback/CallbackInfoReturnable;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        AnnotationNode at = new AnnotationNode(MIXIN + "injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode inject = new AnnotationNode(MIXIN + "injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("getStepHeight")), "at", new ArrayList<>(List.of(at))));
        m.visibleAnnotations = new ArrayList<>(List.of(inject));
        ClassNode node = mixin(m);
        assertEquals(Mixin1201.RETARGETED, Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), FORGE));
        assertEquals(List.of(STEP), Mixin1201.targetsOf(node));
    }

    @Test
    void aCallAsksTheLayersMethod() {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "test/Caller";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "ask", "(L" + ENTITY + ";)F", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, ENTITY, "getStepHeight", "()F", false));
        m.instructions.add(new InsnNode(FRETURN));
        m.maxStack = m.maxLocals = 1;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h);
        MethodInsnNode call = (MethodInsnNode) m.instructions.get(1);
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/EntityCompat.stepHeight", call.owner + "." + call.name);
        assertEquals(INVOKESTATIC, call.getOpcode());
    }
}
