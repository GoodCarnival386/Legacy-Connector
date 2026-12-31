package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.21.1's {@code CrossbowItem.getChargeDuration} also takes the shooter. A mod that changes the time a mob waits (a {@code @ModifyExpressionValue} of the
 * call in {@code CrossbowAttack} or {@code RangedCrossbowAttackGoal}, with the method's own parameters after the value) keeps its hook: no table row, the
 * call only gained a parameter.
 */
class CrossbowChargeTime1201Test implements Opcodes {
    private static final String OLD = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;)I";
    private static final String NEW = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I";
    private static final String MODIFY_EXPRESSION = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";

    private static void follows(String target, String selector, String params) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "m/ChargeTimeMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        String desc = "(I" + params + ")I";
        MethodNode h = new MethodNode(ACC_PRIVATE, "waitFor", desc, null, null);
        h.instructions.add(new VarInsnNode(ILOAD, 1));
        h.instructions.add(new InsnNode(IRETURN));
        h.maxLocals = 2 + Type.getArgumentTypes(desc).length;
        h.maxStack = 1;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", OLD));
        AnnotationNode a = new AnnotationNode(MODIFY_EXPRESSION);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(at))));
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(h);

        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);

        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertEquals(desc, h.desc, "the handler keeps its shape: it only sees the answer");
        assertEquals(MODIFY_EXPRESSION, h.visibleAnnotations.get(0).desc);
        assertEquals(NEW, at.values.get(at.values.indexOf("target") + 1));
    }

    @Test
    void theBrainBehaviourKeepsTheHook() {
        follows("net/minecraft/world/entity/ai/behavior/CrossbowAttack", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V",
                "Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;");
    }

    @Test
    void theGoalKeepsTheHook() {
        follows("net/minecraft/world/entity/ai/goal/RangedCrossbowAttackGoal", "tick()V", "");
    }
}
