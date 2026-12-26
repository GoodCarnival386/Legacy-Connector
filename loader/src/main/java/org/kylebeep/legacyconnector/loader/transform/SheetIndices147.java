package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * 1.4.7 and older: a texture is an index 0 to 255 into a sheet of 16 by 16 tiles. The layer also hands out indices past 255 (ModLoader's added tiles, and tiles for
 * blocks and items newer than the sheet, runtime {@code SpriteSheets147}). Two things mods do with an index do not survive that:
 * <ul>
 *     <li>{@code index & 15} with {@code index & 240}, the column and row of a face renderer copied from the game's: the row starts over at 0, another tile is
 *     drawn. The {@code & 240} of a local that is also masked with 15, in a method that computes with fractions, becomes {@code SpriteSheets147.rowBits};</li>
 *     <li>an array of the sheet's 256 tiles read at the index (a minimap's tile colours): it throws. The index a texture question answered goes through
 *     {@code SpriteSheets147.arrayIndex} when it reaches an array read in the same method.</li>
 * </ul>
 * Runs after {@link ShimLinker} and the member redirects, which turn the texture questions into calls of the runtime's helper.
 */
public final class SheetIndices147 {
    private static final String SHEETS = "org/kylebeep/legacyconnector/v1_6_4/bridge/SpriteSheets147";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_6_4/bridge/Redirects147";
    private static final Set<String> QUESTIONS = Set.of("itemIconIndex", "stackIconIndex", "blockTextureFromSide", "blockTexture", "itemIconIndexOfStack",
            "itemIconIndexOfPass", "itemIconIndexFromDamagePass");

    private SheetIndices147() {}

    /** @return the number of places rewritten */
    public static int apply(ClassNode node, LegacyVersion version) {
        if (!version.flatNames()) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            n += arrays(node, m) + rows(m);
        }
        return n;
    }

    private static int rows(MethodNode m) {
        List<AbstractInsnNode> masks = new ArrayList<>();
        java.util.Set<Integer> columns = new java.util.HashSet<>();
        boolean fractions = false;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            fractions |= i.getOpcode() == Opcodes.I2F || i.getOpcode() == Opcodes.I2D;
            if (i.getOpcode() != Opcodes.ILOAD || !(next(i) instanceof IntInsnNode c) || next(c) == null || next(c).getOpcode() != Opcodes.IAND) continue;
            if (c.operand == 15) columns.add(((VarInsnNode) i).var);
            else if (c.operand == 240) masks.add(i);
        }
        if (!fractions) return 0; // whole numbers only: the nibbles of a byte (an emulated processor's decimal addition), not a place in an image
        int n = 0;
        for (AbstractInsnNode load : masks) {
            if (!columns.contains(((VarInsnNode) load).var)) continue;
            AbstractInsnNode constant = next(load);
            m.instructions.set(next(constant), new MethodInsnNode(Opcodes.INVOKESTATIC, SHEETS, "rowBits", "(I)I", false));
            m.instructions.remove(constant);
            n++;
        }
        return n;
    }

    private static int arrays(ClassNode node, MethodNode m) {
        boolean asks = false, reads = false;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            asks |= question(i);
            reads |= arrayRead(i);
        }
        if (!asks || !reads) return 0;
        Frame<SourceValue>[] frames;
        try {
            frames = new Analyzer<>(new Origins()).analyze(node.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        int n = 0;
        for (int i = 0; i < insns.length; i++) {
            if (!arrayRead(insns[i]) || frames[i] == null) continue;
            boolean index = false;
            for (AbstractInsnNode source : frames[i].getStack(frames[i].getStackSize() - 1).insns) index |= question(source);
            if (!index) continue;
            m.instructions.insertBefore(insns[i], new MethodInsnNode(Opcodes.INVOKESTATIC, SHEETS, "arrayIndex", "(I)I", false));
            n++;
        }
        return n;
    }

    /** Values keep the instruction that made them through locals and stack copies. */
    private static final class Origins extends SourceInterpreter {
        Origins() {
            super(Opcodes.ASM9);
        }

        @Override
        public SourceValue copyOperation(AbstractInsnNode insn, SourceValue value) {
            return value;
        }
    }

    private static boolean arrayRead(AbstractInsnNode i) {
        return i.getOpcode() >= Opcodes.IALOAD && i.getOpcode() <= Opcodes.SALOAD;
    }

    private static boolean question(AbstractInsnNode i) {
        if (!(i instanceof MethodInsnNode m)) return false;
        return m.owner.equals(HELPER) ? QUESTIONS.contains(m.name) : m.name.equals("getBlockTextureFromSideAndMetadata") && m.desc.equals("(II)I");
    }

    private static AbstractInsnNode next(AbstractInsnNode i) {
        do i = i.getNext(); while (i != null && i.getOpcode() < 0);
        return i;
    }
}
