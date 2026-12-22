package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A covered row: AE2's and BYG's HEAD hook of LevelLightEngine.onBlockEmissionIncrease (cancel for zero emission) has no 1.21.1 target, and 1.21.1's
 * light engine already skips zero emission. The injection is removed but reported as covered by 1.21.1, not counted as dropped.
 */
class CoveredTarget1201Test {
    @Test
    void aCoveredHookIsRemovedButNotCountedAsALoss() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/LightMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/world/level/lighting/LevelLightEngine")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        MethodNode m = new MethodNode(ACC_PUBLIC, "onBlockEmissionIncrease",
                "(Lnet/minecraft/core/BlockPos;ILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 4;
        m.maxStack = 1;
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("onBlockEmissionIncrease")), "at", new ArrayList<Object>(List.of(at)),
                "cancellable", true));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.16.5"), st);
        assertEquals(0, st.repair.dropped, st.repair.notes.toString());
        assertEquals(1, st.repair.covered, st.repair.notes.toString());
        assertTrue(st.repair.droppedTargets.isEmpty(), st.repair.droppedTargets.toString());
        String summary = st.droppedSummary();
        assertTrue(summary != null && summary.startsWith("0 mixin injection(s) dropped") && summary.contains("\ncovered ")
                && summary.contains("BlockLightEngine.checkNode"), String.valueOf(summary));
    }

    private static ClassNode mixin(String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/HookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        return n;
    }

    private static Mixin1201.Stats translate(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource("1.19.2"), st);
        return st;
    }

    /** A HEAD hook of {@code setRepairCost(int)} whose handler calls {@code called} on the stack. */
    private static Mixin1201.Stats repairCostHook(String called) {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode m = new MethodNode(ACC_PUBLIC, "hook", "(ILorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(org.objectweb.asm.Opcodes.ACONST_NULL));
        m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode("RepairCost"));
        m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/ItemStack", called,
                "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        m.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of("Lnet/minecraft/world/item/ItemStack;setRepairCost(I)V")), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        return translate(n);
    }

    @Test
    void aRowWithAConditionSpeaksOnlyForTheHooksItWasReadFor() {
        Mixin1201.Stats same = repairCostHook("removeTagKey");
        assertEquals(1, same.repair.covered, same.repair.notes.toString());
        assertEquals(0, same.repair.dropped, same.repair.notes.toString());
        Mixin1201.Stats other = repairCostHook("somethingElse");
        assertEquals(0, other.repair.covered, other.repair.notes.toString());
        assertEquals(1, other.repair.dropped, other.repair.notes.toString());
    }

    /** An overwrite of Forge's getStepHeight that reads the step attribute, and with {@code scaler} also asks the mod's own class. */
    private static Mixin1201.Stats stepHeightOverwrite(boolean scaler) {
        ClassNode n = mixin("net/neoforged/neoforge/common/extensions/IEntityExtension");
        n.access |= org.objectweb.asm.Opcodes.ACC_INTERFACE;
        MethodNode m = new MethodNode(ACC_PUBLIC, "getStepHeight", "()F", null, null);
        m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(org.objectweb.asm.Opcodes.GETSTATIC, "net/neoforged/neoforge/common/NeoForgeMod",
                "STEP_HEIGHT_ADDITION", "Lnet/neoforged/neoforge/registries/DeferredHolder;"));
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.POP));
        if (scaler) m.instructions.add(new org.objectweb.asm.tree.MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC, "m/Scales", "scale", "()F", false));
        else m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.FCONST_1));
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.FRETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        m.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        n.methods.add(m);
        return translate(n);
    }

    @Test
    void anOverwriteThatAlsoRunsTheModsOwnCodeStaysALoss() {
        Mixin1201.Stats plain = stepHeightOverwrite(false);
        assertEquals(1, plain.repair.covered, plain.repair.notes.toString());
        assertEquals(0, plain.repair.dropped, plain.repair.notes.toString());
        Mixin1201.Stats scaled = stepHeightOverwrite(true);
        assertEquals(0, scaled.repair.covered, scaled.repair.notes.toString());
        assertEquals(1, scaled.repair.dropped, scaled.repair.notes.toString());
    }

    /** A @ModifyExpressionValue at the {@code hasTag} call of an ItemStack method. */
    private static Mixin1201.Stats hasTagPoint(String method) {
        ClassNode n = mixin("net/minecraft/world/item/ItemStack");
        MethodNode m = new MethodNode(ACC_PUBLIC, "hook", "(Z)Z", null, null);
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.IRETURN));
        m.maxLocals = 2;
        m.maxStack = 1;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "Lnet/minecraft/world/item/ItemStack;hasTag()Z"));
        AnnotationNode inj = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;");
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(method)), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        return translate(n);
    }

    @Test
    void anInjectionPointIsCoveredOnlyInTheMethodTheRowNames() {
        Mixin1201.Stats tooltip = hasTagPoint("getTooltipLines");
        assertEquals(1, tooltip.repair.covered, tooltip.repair.notes.toString());
        assertEquals(0, tooltip.repair.atDropped, tooltip.repair.notes.toString());
        Mixin1201.Stats elsewhere = hasTagPoint("getHoverName");
        assertEquals(0, elsewhere.repair.covered, elsewhere.repair.notes.toString());
        assertEquals(1, elsewhere.repair.atDropped, elsewhere.repair.notes.toString());
    }

    @Test
    void aMixinOfAGoneClassWithARowIsNoDroppedClass() {
        ClassNode n = mixin("net/minecraft/client/resources/PackResourcesAdapterV4");
        Mixin1201.Stats st = translate(n);
        assertEquals(1, st.repair.covered, st.repair.notes.toString());
        assertTrue(st.dropped.isEmpty(), st.dropped.toString());
        assertTrue(st.droppedClasses.contains(n.name), "the class is still no mixin");
    }
}
