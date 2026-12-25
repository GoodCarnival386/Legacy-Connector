package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Hooks into lambdas of 1.20.1 whose work 1.21.1 does in another method: the F3 screen's text (a font scale around both columns) and the random offset of
 * plants (a planter that keeps its plant in the middle). The real index of 1.21.1's members is asked.
 */
class MovedLambda1201Test {
    private static final String SCREEN = "net/minecraft/client/gui/components/DebugScreenOverlay", GG = "Lnet/minecraft/client/gui/GuiGraphics;";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockBehaviour$BlockStateBase", VEC = "Lnet/minecraft/world/phys/Vec3;";
    private static final String GETTER = "Lnet/minecraft/world/level/BlockGetter;", POS = "Lnet/minecraft/core/BlockPos;";
    private static final String OLD_OFFSET = "(" + GETTER + POS + "Lnet/minecraft/world/level/block/state/BlockBehaviour$OffsetFunction;)" + VEC;
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", MODIFY_RETURN = "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;";

    private static AnnotationNode injector(String kind, String selector, Object... at) {
        AnnotationNode point = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        point.values = new ArrayList<>(List.of(at));
        AnnotationNode a = new AnnotationNode(kind);
        a.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(selector)), "at", new ArrayList<>(List.of(point))));
        return a;
    }

    private static MethodNode hook(String desc, AnnotationNode a, int answer) {
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC, "hook", desc, null, null);
        if (answer > 0) h.instructions.add(new VarInsnNode(Opcodes.ALOAD, answer));
        h.instructions.add(new InsnNode(answer > 0 ? Opcodes.ARETURN : Opcodes.RETURN));
        h.maxLocals = 4;
        h.maxStack = 1;
        h.visibleAnnotations = new ArrayList<>(List.of(a));
        return h;
    }

    private static InjectionRepair.Counts run(String host, MethodNode h) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(h);
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(host), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(0, counts.dropped, counts.notes.toString());
        assertEquals(0, counts.atDropped, counts.notes.toString());
        assertFalse(counts.notes.stream().anyMatch(n -> n.contains("applies nowhere")), counts.notes.toString());
        return counts;
    }

    private static Object value(AnnotationNode a, String key) {
        int i = a.values.indexOf(key);
        return i < 0 ? null : a.values.get(i + 1);
    }

    private static AnnotationNode point(AnnotationNode a) {
        return (AnnotationNode) ((List<?>) value(a, "at")).get(0);
    }

    @Test
    void theStartOfTheTextIsTheStartOfTheLambda() {
        AnnotationNode a = injector(INJECT, "L" + SCREEN + ";lambda$render$1(" + GG + ")V", "value", "HEAD");
        run(SCREEN, hook("(" + GG + CI + ")V", a, 0));
        assertTrue(String.valueOf(value(a, "method")).contains("lambda$render$2(" + GG + ")V"), String.valueOf(a.values));
        assertEquals("HEAD", value(point(a), "value"));
    }

    @Test
    void theRightColumnIsTheSecondDrawing() {
        AnnotationNode a = injector(INJECT, "L" + SCREEN + ";lambda$render$1(" + GG + ")V", "value", "INVOKE", "target",
                "L" + SCREEN + ";drawSystemInformation(" + GG + ")V", "shift", new String[] {"Lorg/spongepowered/asm/mixin/injection/At$Shift;", "AFTER"});
        run(SCREEN, hook("(" + GG + CI + ")V", a, 0));
        assertTrue(String.valueOf(value(a, "method")).contains("lambda$render$2(" + GG + ")V"), String.valueOf(a.values));
        AnnotationNode at = point(a);
        assertEquals("L" + SCREEN + ";renderLines(" + GG + "Ljava/util/List;Z)V", value(at, "target"));
        assertEquals(1, value(at, "ordinal"));
        assertEquals("AFTER", ((String[]) value(at, "shift"))[1], "the pose is popped after the column, as before");
    }

    @SuppressWarnings("unchecked")
    private static MethodNode offsetHook(AnnotationNode a, boolean byIndex) {
        MethodNode h = hook("(" + VEC + GETTER + POS + ")" + VEC, a, 1);
        h.invisibleParameterAnnotations = (List<AnnotationNode>[]) new List<?>[3];
        for (int p = 1; p < 3; p++) {
            AnnotationNode local = new AnnotationNode(LOCAL);
            local.values = new ArrayList<>(byIndex ? List.of("argsOnly", true, "index", p) : List.of("argsOnly", true));
            h.invisibleParameterAnnotations[p] = new ArrayList<>(List.of(local));
        }
        return h;
    }

    @Test
    void theOffsetOfAPlantIsTheMethodsOwnResult() {
        AnnotationNode a = injector(MODIFY_RETURN, "L" + STATE + ";lambda$getOffset$0" + OLD_OFFSET, "value", "RETURN");
        MethodNode h = offsetHook(a, false);
        run(STATE, h);
        assertTrue(String.valueOf(value(a, "method")).contains(";getOffset(" + GETTER + POS + ")" + VEC), String.valueOf(a.values));
        assertEquals("(" + VEC + GETTER + POS + ")" + VEC, h.desc, "the level and the position are found by their types");
    }

    /** A parameter named by its slot is not followed: the slot may hold something else in the new method. */
    @Test
    void aParameterNamedByItsSlotIsNotFollowed() {
        AnnotationNode a = injector(MODIFY_RETURN, "L" + STATE + ";lambda$getOffset$0" + OLD_OFFSET, "value", "RETURN");
        ClassNode node = new ClassNode();
        node.name = "mod/mixin/LambdaMixin";
        node.methods.add(offsetHook(a, true));
        InjectionRepair.Counts counts = new InjectionRepair.Counts();
        InjectionRepair.run(node, List.of(STATE), new McHostIndex1201(new Mc1201Hierarchy()), Map.of(), counts);
        assertEquals(1, counts.dropped, counts.notes.toString());
    }
}
