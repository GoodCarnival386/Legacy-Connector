package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Jars for Minecraft 1.3.2 and older only: up to that version {@code RenderBlocks} drew a face as large as the BLOCK's bounds were at that moment, so a renderer
 * builds a chair from {@code block.setBlockBounds(leg); renderBlocks.renderStandardBlock(block, ...)}, box after box. 1.4 gave {@code RenderBlocks} bounds of its own,
 * which a renderer copies from the block with {@code setRenderBoundsFromBlock} first; without that call every box was drawn with the bounds the draw began with, a cube.
 * This puts the call in front of each such draw. Runs after {@link ShimLinker}, when the calls name the shim.
 */
public final class DrawnBounds132 {
    private DrawnBounds132() {}

    private static final String RENDER_BLOCKS = "net/minecraft/client/renderer/RenderBlocks";
    /** What read the block's bounds, by its 1.4.7 name. The shapes of vanilla's own render types (stairs, fences) set the boxes they draw themselves. */
    private static final Set<String> DRAWS = Set.of("renderBottomFace", "renderTopFace", "renderEastFace", "renderWestFace", "renderNorthFace", "renderSouthFace",
            "renderStandardBlock", "renderStandardBlockWithColorMultiplier", "renderStandardBlockWithAmbientOcclusion");

    /** @return the number of draws that got the call */
    public static int apply(ClassNode node, Hierarchy hierarchy, LegacyVersion version) {
        String renderBlocks = version.linkPrefix() + RENDER_BLOCKS;
        String block = "L" + version.linkPrefix() + "net/minecraft/block/Block;";
        int n = 0;
        for (MethodNode method : node.methods) {
            if (method.instructions == null) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode m) || m.getOpcode() == Opcodes.INVOKESTATIC || !DRAWS.contains(m.name) || !m.desc.startsWith("(" + block)) continue;
                if (!isRenderBlocks(m.owner, renderBlocks, hierarchy)) continue;
                method.instructions.insertBefore(m, copyBounds(method, m, renderBlocks, block));
                n++;
            }
        }
        return n;
    }

    /** The arguments behind the block go into new locals, the renderer and the block are doubled for the call, and the arguments come back. */
    private static InsnList copyBounds(MethodNode method, MethodInsnNode draw, String renderBlocks, String block) {
        Type[] args = Type.getArgumentTypes(draw.desc);
        InsnList out = new InsnList();
        int[] slots = new int[args.length];
        int next = method.maxLocals;
        for (int i = 1; i < args.length; i++) {
            slots[i] = next;
            next += args[i].getSize();
        }
        for (int i = args.length - 1; i > 0; i--) out.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slots[i]));
        out.add(new InsnNode(Opcodes.DUP2));
        out.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, renderBlocks, "setRenderBoundsFromBlock", "(" + block + ")V", false));
        for (int i = 1; i < args.length; i++) out.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slots[i]));
        method.maxLocals = next;
        method.maxStack += 2;
        return out;
    }

    private static boolean isRenderBlocks(String owner, String renderBlocks, Hierarchy hierarchy) {
        for (int depth = 0; owner != null && depth < 16; depth++) {
            if (owner.equals(renderBlocks)) return true;
            ClassInfo info = hierarchy == null ? null : hierarchy.find(owner);
            owner = info == null ? null : info.superName;
        }
        return false;
    }
}
