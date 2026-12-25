package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** A 1.3.2 renderer's draws take the block's bounds of that moment; the operands of the draw are the same afterwards. */
class DrawnBounds132Test {
    private static final String P = LegacyVersion.V1_4_7.linkPrefix();
    private static final String RB = P + "net/minecraft/client/renderer/RenderBlocks", BLOCK = P + "net/minecraft/block/Block";

    /** {@code static void draw(RenderBlocks, Block, int, double)}: one draw with the operands from the parameters. */
    private static MethodNode draw(String name, String rest, String ret, int... loads) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "draw", "(L" + RB + ";L" + BLOCK + ";ID)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        for (int l : loads) m.instructions.add(new VarInsnNode(l, l == Opcodes.ILOAD ? 2 : 3));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, RB, name, "(L" + BLOCK + ";" + rest + ")" + ret, false));
        if (!ret.equals("V")) m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 5;
        m.maxStack = 10;
        return m;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    @Test
    void aDrawCopiesTheBlocksBoundsFirst() throws AnalyzerException {
        ClassNode node = new ClassNode();
        node.name = "Renderer";
        MethodNode standard = draw("renderStandardBlock", "III", "Z", Opcodes.ILOAD, Opcodes.ILOAD, Opcodes.ILOAD);
        MethodNode face = draw("renderBottomFace", "DDDI", "V", Opcodes.DLOAD, Opcodes.DLOAD, Opcodes.DLOAD, Opcodes.ILOAD);
        MethodNode stairs = draw("renderBlockStairs", "III", "Z", Opcodes.ILOAD, Opcodes.ILOAD, Opcodes.ILOAD);
        node.methods.addAll(List.of(standard, face, stairs));

        assertEquals(2, DrawnBounds132.apply(node, null, LegacyVersion.V1_4_7));
        assertEquals(List.of("setRenderBoundsFromBlock", "renderStandardBlock"), calls(standard));
        assertEquals(List.of("setRenderBoundsFromBlock", "renderBottomFace"), calls(face));
        assertEquals(List.of("renderBlockStairs"), calls(stairs));
        for (MethodNode m : node.methods) new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }
}
