package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** {@link PlaceSearchFloor}: a search for a place above the old ground ends in a world that starts at -64 (#742). */
class PlaceSearchFloorTest implements Opcodes {
    private static String entity(LegacyVersion v) {
        return v.linkPrefix() + "net/minecraft/entity/Entity";
    }

    private static Hierarchy hierarchy(LegacyVersion v) {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        shim.put(entity(v), new ClassInfo(entity(v), "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("mod/Ghost", new ClassInfo("mod/Ghost", entity(v), List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), v);
    }

    private static void posY(MethodNode m, String field) {
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETFIELD, "mod/Wander", field, "Lmod/Ghost;");
        m.visitFieldInsn(GETFIELD, "mod/Ghost", "posY", "D");
    }

    /** {@code do { y = host.posY + random * 40 [- target.posY]; } while (!(y > limit));} with y a field, as the reported mod's class has it. */
    private static ClassNode wander(double limit, boolean loop, boolean difference) {
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.name = "mod/Wander";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PRIVATE, "pick", "()V", null, null);
        m.maxStack = 6;
        m.maxLocals = 1;
        Label start = new Label();
        m.visitLabel(start);
        m.visitVarInsn(ALOAD, 0);
        posY(m, "host");
        m.visitMethodInsn(INVOKESTATIC, "java/lang/Math", "random", "()D", false);
        m.visitLdcInsn(40.0D);
        m.visitInsn(DMUL);
        m.visitInsn(DADD);
        if (difference) {
            posY(m, "target");
            m.visitInsn(DSUB);
        }
        m.visitFieldInsn(PUTFIELD, "mod/Wander", "y", "D");
        m.visitVarInsn(ALOAD, 0);
        m.visitFieldInsn(GETFIELD, "mod/Wander", "y", "D");
        m.visitLdcInsn(limit);
        m.visitInsn(DCMPL);
        Label end = new Label();
        m.visitJumpInsn(IFLE, loop ? start : end);
        m.visitLabel(end);
        m.visitInsn(RETURN);
        n.methods.add(m);
        return n;
    }

    /** As the linker leaves a 1.7.10 class for this pass: the entity's height is read through its accessor. */
    private static ClassNode linked(ClassNode n) {
        for (MethodNode m : n.methods) {
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof FieldInsnNode f && f.name.equals("posY")) {
                    String e = entity(LegacyVersion.V1_7_10);
                    m.instructions.set(in, new MethodInsnNode(INVOKESTATIC, e, "mcc$get$posY", "(L" + e + ";)D", false));
                }
            }
        }
        return n;
    }

    @Test
    void aHeightReadThroughTheAccessorCounts() throws Exception {
        ClassNode n = linked(wander(10.0D, true, false));
        assertEquals(1, run(n, LegacyVersion.V1_7_10));
        new Analyzer<>(new BasicVerifier()).analyze(n.name, n.methods.get(0));
        assertEquals(0, run(linked(wander(10.0D, true, true)), LegacyVersion.V1_7_10), "a difference of two heights");
        assertEquals(0, run(linked(wander(10.0D, false, false)), LegacyVersion.V1_7_10), "no loop");
    }

    private static int run(ClassNode n, LegacyVersion v) {
        return PlaceSearchFloor.apply(n, hierarchy(v), v);
    }

    @Test
    void theTestCountsFromTheBottomOfTheHostsWorld() throws Exception {
        for (LegacyVersion v : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2)) {
            ClassNode n = wander(10.0D, true, false);
            assertEquals(1, run(n, v), v.id());
            MethodNode m = n.methods.get(0);
            List<String> tail = new ArrayList<>();
            boolean stored = false;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (stored && in instanceof FieldInsnNode f) tail.add(f.name);
                if (stored && in instanceof MethodInsnNode c) tail.add(c.name);
                stored |= in.getOpcode() == PUTFIELD;
            }
            assertEquals(List.of("y", "host", "shiftBottom"), tail);
            new Analyzer<>(new BasicVerifier()).analyze(n.name, m);
        }
    }

    @Test
    void otherComparisonsStay() {
        assertEquals(0, run(wander(10.0D, false, false), LegacyVersion.V1_7_10), "no loop: it ends either way");
        assertEquals(0, run(wander(10.0D, true, true), LegacyVersion.V1_7_10), "a difference of two heights");
        assertEquals(0, run(wander(100.0D, true, false), LegacyVersion.V1_7_10), "not the old ground");
    }
}
