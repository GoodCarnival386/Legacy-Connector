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
}
