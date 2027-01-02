package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A 1.7.10 jar's {@code rayTrace} calls ask for the miss object; older jars keep null. */
class RayMiss1710Test implements Opcodes {
    private static final String P = LegacyVersion.V1_7_10.linkPrefix();
    private static final String LIVING = P + "net/minecraft/entity/EntityLivingBase";
    private static final String DESC = "(DF)L" + P + "net/minecraft/util/MovingObjectPosition;";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        shim.put(LIVING, new ClassInfo(LIVING, "java/lang/Object", List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_7_10);
        h.addLocal(new ClassInfo("mod/Beast", LIVING, List.of(), ACC_PUBLIC));
        return h;
    }

    private static ClassNode caller(String owner, String name) {
        ClassNode n = new ClassNode();
        n.name = "mod/Aim";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "aim", "()V", null, null);
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, owner, name, DESC, false));
        n.methods.add(m);
        return n;
    }

    private static String called(ClassNode n) {
        return ((MethodInsnNode) n.methods.get(0).instructions.getFirst()).name;
    }

    @Test
    void anEntitysRayAsksForTheMissObject() {
        ClassNode n = caller("mod/Beast", "rayTrace");
        assertEquals(1, RayMiss1710.apply(n, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals("mcc$rayTraceOrMiss", called(n));
    }

    @Test
    void olderVersionsAndOtherClassesKeepTheirCall() {
        ClassNode old = caller(LIVING, "rayTrace");
        assertEquals(0, RayMiss1710.apply(old, hierarchy(), LegacyVersion.V1_6_4));
        ClassNode other = caller("mod/Tracer", "rayTrace");
        assertEquals(0, RayMiss1710.apply(other, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals("rayTrace", called(other));
    }
}
