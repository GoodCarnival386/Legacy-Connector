package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class SheetIndices147Test {
    private static final String BLOCK = "legacyconnector/v1_7_10/net/minecraft/block/Block";

    private static ClassNode with(MethodNode m) {
        ClassNode node = new ClassNode();
        node.name = "mod/Foo";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        return node;
    }

    private static int calls(ClassNode node, String name) {
        int n = 0;
        for (AbstractInsnNode i : node.methods.get(0).instructions) if (i instanceof MethodInsnNode m && m.name.equals(name)) n++;
        return n;
    }

    /** {@code int u = (tile & 15) << 4, v = tile & 240;} (v as a fraction of the image), or without the column. */
    private static ClassNode face(boolean column) {
        return face(column, true);
    }

    private static ClassNode face(boolean column, boolean fractions) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "face", "(I)V", null, null);
        if (column) {
            m.visitVarInsn(Opcodes.ILOAD, 0);
            m.visitIntInsn(Opcodes.BIPUSH, 15);
            m.visitInsn(Opcodes.IAND);
            m.visitInsn(Opcodes.ICONST_4);
            m.visitInsn(Opcodes.ISHL);
            m.visitVarInsn(Opcodes.ISTORE, 1);
        }
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitIntInsn(Opcodes.SIPUSH, 240);
        m.visitInsn(Opcodes.IAND);
        if (fractions) m.visitInsn(Opcodes.I2F);
        m.visitVarInsn(fractions ? Opcodes.FSTORE : Opcodes.ISTORE, 2);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(2, 3);
        return with(m);
    }

    @Test
    void theRowOfATileKeepsIndicesPastTheSheet() {
        ClassNode node = face(true);
        assertEquals(1, SheetIndices147.apply(node, LegacyVersion.V1_4_7));
        assertEquals(1, calls(node, "rowBits"));
        assertEquals(0, SheetIndices147.apply(node, LegacyVersion.V1_4_7));
    }

    @Test
    void anotherMaskAndLaterVersionsAreLeftAlone() {
        assertEquals(0, SheetIndices147.apply(face(false), LegacyVersion.V1_4_7));
        assertEquals(0, SheetIndices147.apply(face(true, false), LegacyVersion.V1_4_7), "the nibbles of a byte");
        assertEquals(0, SheetIndices147.apply(face(true), LegacyVersion.V1_5_2));
    }

    /** {@code int tile = block.getBlockTextureFromSideAndMetadata(1, meta); return colors[tile] + colors[meta];} */
    @Test
    void anArrayOfTilesIsReadInside() {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "color", "(L" + BLOCK + ";[II)I", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitVarInsn(Opcodes.ILOAD, 2);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BLOCK, "getBlockTextureFromSideAndMetadata", "(II)I", false);
        m.visitVarInsn(Opcodes.ISTORE, 3);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitVarInsn(Opcodes.ILOAD, 3);
        m.visitInsn(Opcodes.IALOAD);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitVarInsn(Opcodes.ILOAD, 2);
        m.visitInsn(Opcodes.IALOAD);
        m.visitInsn(Opcodes.IADD);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(3, 4);
        ClassNode node = with(m);
        assertEquals(1, SheetIndices147.apply(node, LegacyVersion.V1_4_7));
        assertEquals(1, calls(node, "arrayIndex"));
    }
}
