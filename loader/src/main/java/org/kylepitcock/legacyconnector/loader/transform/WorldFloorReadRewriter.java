package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashMap;
import java.util.Map;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * 1.7.10's worlds had bedrock at y=0 in every column, and mod code reads that layer by its literal height to ask "is there ground
 * under this column": Too Much TNT's house TNTs build only where {@code world.getBlock(x, 0, z).isOpaqueCube()} (#694). A modern
 * overworld starts at -64 and has deepslate, caves or (superflat) air at y=0, so the house was never built there. This pass makes such
 * reads look at the world's real bottom layer.
 *
 * <p>Rule. A call of {@code getBlock(III)} or {@code getBlockMetadata(III)} on a legacy {@code World} or {@code IBlockAccess} (or a
 * subtype) whose y argument is exactly the constant {@code 0} (the one instruction pushing it is {@code iconst_0}, found by
 * {@link SourceInterpreter}) becomes {@code BuildHeight.floorBlock}/{@code floorMeta(world, x, 0, z)}, which read at the world's bottom
 * plus that 0: the same in worlds and generation views that keep 1.7.10's range. Only these reads: a write to y=0 keeps its height.
 * The stack is unchanged (a static call with the receiver as its first argument), so the stack map frames stay valid.</p>
 */
public final class WorldFloorReadRewriter {
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_7_10/bridge/BuildHeight";

    private WorldFloorReadRewriter() {}

    /** Number of reads rewritten in the class. */
    public static int apply(ClassNode node, Hierarchy hierarchy, LegacyVersion version) {
        if (version.family() != LegacyVersion.V1_7_10) return 0;
        String world = version.linkPrefix() + "net/minecraft/world/World";
        String access = version.linkPrefix() + "net/minecraft/world/IBlockAccess";
        String blockDesc = "(III)L" + version.linkPrefix() + "net/minecraft/block/Block;";
        Map<String, Boolean> worldLike = new HashMap<>();
        int rewritten = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !hasCandidate(m, blockDesc)) continue;
            Frame<SourceValue>[] frames;
            try {
                frames = new Analyzer<>(new SourceInterpreter()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue; // leave a method the analyzer cannot follow as it is
            }
            AbstractInsnNode[] insns = m.instructions.toArray();
            for (int i = 0; i < insns.length; i++) {
                if (!(insns[i] instanceof MethodInsnNode call) || !isRead(call, blockDesc)) continue;
                if (!worldLike.computeIfAbsent(call.owner, o -> isWorldLike(o, world, access, hierarchy, 0))) continue;
                Frame<SourceValue> f = frames[i];
                if (f == null || f.getStackSize() < 4) continue;
                SourceValue y = f.getStack(f.getStackSize() - 2);
                if (y.insns.size() != 1 || y.insns.iterator().next().getOpcode() != Opcodes.ICONST_0) continue;
                boolean block = call.desc.equals(blockDesc);
                String desc = "(L" + access + ";III)" + (block ? "L" + version.linkPrefix() + "net/minecraft/block/Block;" : "I");
                m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, block ? "floorBlock" : "floorMeta", desc, false));
                rewritten++;
            }
        }
        return rewritten;
    }

    private static boolean hasCandidate(MethodNode m, String blockDesc) {
        boolean zero = false, read = false;
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.ICONST_0) zero = true;
            else if (insn instanceof MethodInsnNode call && isRead(call, blockDesc)) read = true;
            if (zero && read) return true;
        }
        return false;
    }

    private static boolean isRead(MethodInsnNode call, String blockDesc) {
        if (call.getOpcode() != Opcodes.INVOKEVIRTUAL && call.getOpcode() != Opcodes.INVOKEINTERFACE) return false;
        return call.name.equals("getBlock") && call.desc.equals(blockDesc) || call.name.equals("getBlockMetadata") && call.desc.equals("(III)I");
    }

    private static boolean isWorldLike(String name, String world, String access, Hierarchy hierarchy, int depth) {
        if (name == null || depth > 32) return false;
        if (name.equals(world) || name.equals(access)) return true;
        if (name.startsWith("java/")) return false;
        ClassInfo info = hierarchy.find(name);
        if (info == null) return false;
        if (isWorldLike(info.superName, world, access, hierarchy, depth + 1)) return true;
        for (String i : info.interfaces) if (isWorldLike(i, world, access, hierarchy, depth + 1)) return true;
        return false;
    }
}
