package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** The three places of the mod's placeWalls, with the local variables 0.24.1 has there. */
class TownWallGround1710Test implements Opcodes {
    private static final String WORLD = "L" + LegacyVersion.V1_7_10.linkPrefix() + "net/minecraft/world/World;";

    private static ClassNode wall(String name, int post) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(V1_6, ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "placeWalls", "(" + WORLD + "Ljava/util/List;IIILjava/lang/Object;Z)V", null, null);
        m.visitCode();
        m.visitInsn(ACONST_NULL);
        m.visitTypeInsn(CHECKCAST, "[[B");
        m.visitVarInsn(ASTORE, 11);
        for (int local : new int[] {7, 8, 21, 22}) {
            m.visitInsn(ICONST_0);
            m.visitVarInsn(ISTORE, local);
        }
        int[][] places = {{7, 21, 31}, {8, 22, 32}};
        for (int[] p : places) {
            m.visitVarInsn(ILOAD, p[0]);
            m.visitVarInsn(ILOAD, p[1]);
            m.visitInsn(IADD);
            m.visitVarInsn(ISTORE, p[2]);
        }
        m.visitVarInsn(ILOAD, post);
        m.visitVarInsn(ISTORE, 34);
        Label search = new Label(), found = new Label();
        m.visitLabel(search);
        m.visitVarInsn(ILOAD, 34);
        m.visitInsn(ICONST_1);
        m.visitJumpInsn(IF_ICMPLE, found);
        m.visitIincInsn(34, -1);
        m.visitJumpInsn(GOTO, search);
        m.visitLabel(found);
        m.visitVarInsn(ILOAD, 34);
        m.visitIntInsn(BIPUSH, 9);
        m.visitInsn(IADD);
        m.visitVarInsn(ISTORE, 36);
        Label same = new Label();
        m.visitVarInsn(ILOAD, 36);
        m.visitJumpInsn(IFLE, same);
        m.visitIincInsn(36, 1);
        m.visitLabel(same);
        m.visitVarInsn(ILOAD, 34);
        m.visitVarInsn(ISTORE, 38);
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    @Test
    void theValuesAreAskedOnEveryWay() throws Exception {
        ClassNode node = wall(TownWallGround1710.OWNER, 3);
        assertEquals(3, TownWallGround1710.apply(node, LegacyVersion.V1_7_10));
        var m = node.methods.get(0);
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
        int calls = 0;
        for (var insn : m.instructions) {
            if (!(insn instanceof MethodInsnNode c)) continue;
            calls++;
            assertEquals(TownWallGround1710.HOOKS, c.owner);
            if (c.name.equals("floor")) {
                assertEquals("([[BII)I", c.desc);
                assertEquals(IF_ICMPLE, c.getNext().getOpcode());
                continue;
            }
            assertEquals(c.name.equals("start") ? 34 : 36, ((VarInsnNode) c.getNext()).var);
            assertEquals(c.name.equals("start") ? "(" + WORLD + "[[BIIIII)I" : "([[BIIII)I", c.desc);
        }
        assertEquals(3, calls);
        // the jump over the correction of the top lands before the question, not behind it
        for (var insn : m.instructions) {
            if (insn instanceof org.objectweb.asm.tree.JumpInsnNode j && j.getOpcode() == IFLE) {
                var next = j.label.getNext();
                while (next.getOpcode() < 0) next = next.getNext();
                assertEquals(ALOAD, next.getOpcode());
            }
        }
    }

    @Test
    void anotherShapeAnotherClassAndAnotherVersionStay() {
        assertEquals(0, TownWallGround1710.apply(wall(TownWallGround1710.OWNER, 4), LegacyVersion.V1_7_10));
        assertEquals(0, TownWallGround1710.apply(wall("somemod/Wall", 3), LegacyVersion.V1_7_10));
        assertEquals(0, TownWallGround1710.apply(wall(TownWallGround1710.OWNER, 3), LegacyVersion.V1_12_2));
    }
}
