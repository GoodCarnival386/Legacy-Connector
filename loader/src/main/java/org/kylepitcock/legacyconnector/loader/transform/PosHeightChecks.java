package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * The 0..255 build range that code up to Minecraft 1.17.1 hard-codes on a {@code BlockPos}: a multi-block's placement check
 * {@code level.getBlockState(pos).canBeReplaced(context) && pos.getY() < level.getMaxBuildHeight() && pos.getY() >= 0} refused every place below
 * y=0 of a modern overworld (-64 to 319), so on a flat world (surface at -60) nothing could be placed. {@link BuildHeightRewriter} is the same for
 * the {@code (world, x, y, z)} methods of 1.7.10.
 *
 * <p>{@code pos.getY()} directly followed by a comparison with 0 asks the caller's level for its lowest height instead, and one with 255 or 256 for
 * its highest. The runtime helper answers the old range for a world generation view, for a level that has it, and when no level is found.</p>
 *
 * <p>A {@code BlockPos} may be an offset (a multi-block's relative position, the difference of two positions), whose sign must not change meaning.
 * So the comparison is rewritten only when the method shows that this position is a place in a level:</p>
 * <ul>
 * <li>the same local is an argument of a call on a level ({@code level.getBlockState(pos)}), or</li>
 * <li>the position comes from such a holder itself ({@code context.getClickedPos().getY()}, {@code entity.blockPosition().getY()}).</li>
 * </ul>
 * <p>A method that indexes by the height (a chunk's section array, {@code sections[pos.getY() >> 4]}, {@code heights[pos.getY()]}) keeps its checks: they guard the array.
 * The stack is empty below the operands' level loads, so the frames stay valid.</p>
 */
final class PosHeightChecks {
    /** The names of one Minecraft version: position classes, levels, objects that have a level (a context, entity, block entity) and the helper. */
    record Names(Set<String> positions, Set<String> getY, Set<String> levels, Set<String> holders, String helper) {}

    static final String HELPER_1165 = "org/kylepitcock/legacyconnector/v1_16_5/migrate/BuildHeight1165";
    static final String HELPER_1122 = "org/kylepitcock/legacyconnector/v1_12_2/bridge/BuildHeight1122";

    /** The in-place versions up to 1.17.1, by the host's names. */
    static final Names MODERN = modern();
    private static final Names V1122 = v1122(LegacyVersion.V1_12_2.linkPrefix());

    private PosHeightChecks() {}

    private static Names modern() {
        Set<String> holders = Set.of("net/minecraft/world/item/context/UseOnContext", "net/minecraft/world/item/context/BlockPlaceContext",
                "net/minecraft/world/item/context/DirectionalPlaceContext", "net/minecraft/world/level/block/entity/BlockEntity",
                "net/minecraft/world/entity/Entity", "net/minecraft/world/entity/LivingEntity", "net/minecraft/world/entity/player/Player",
                "net/minecraft/server/level/ServerPlayer");
        Set<String> levels = new HashSet<>(LevelHeight1165Pass.LEVEL_LIKE);
        levels.removeAll(holders);
        return new Names(Set.of("net/minecraft/core/BlockPos", "net/minecraft/core/BlockPos$MutableBlockPos", "net/minecraft/core/Vec3i"),
                Set.of("getY"), Set.copyOf(levels), holders, HELPER_1165);
    }

    private static Names v1122(String p) {
        return new Names(Set.of(p + "net/minecraft/util/math/BlockPos", p + "net/minecraft/util/math/BlockPos$MutableBlockPos",
                p + "net/minecraft/util/math/BlockPos$PooledMutableBlockPos", p + "net/minecraft/util/math/Vec3i"),
                Set.of("getY"),
                Set.of(p + "net/minecraft/world/World", p + "net/minecraft/world/WorldServer", p + "net/minecraft/world/IBlockAccess"),
                Set.of(p + "net/minecraft/tileentity/TileEntity", p + "net/minecraft/entity/Entity", p + "net/minecraft/entity/EntityLivingBase",
                        p + "net/minecraft/entity/player/EntityPlayer", p + "net/minecraft/entity/player/EntityPlayerMP"),
                HELPER_1122);
    }

    /** The 1.12.2 family (jars of 1.8.9 to 1.12.2 on its shim); 0 for the others. */
    static int apply1122(ClassNode node, LegacyVersion version) {
        return version.family() == LegacyVersion.V1_12_2 ? apply(node, V1122) : 0;
    }

    /** Number of comparisons rewritten in the class. */
    static int apply(ClassNode node, Names names) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !hasCheck(m, names) || indexesByHeight(m, names)) continue;
            n += apply(node, m, names);
        }
        return n;
    }

    private static boolean isGetY(AbstractInsnNode in, Names names) {
        return in instanceof MethodInsnNode c && c.desc.equals("()I") && names.getY.contains(c.name) && names.positions.contains(c.owner);
    }

    private static AbstractInsnNode next(AbstractInsnNode in) {
        AbstractInsnNode n = in.getNext();
        while (n != null && n.getOpcode() < 0) {
            if (n.getType() == AbstractInsnNode.LABEL || n.getType() == AbstractInsnNode.FRAME) return null;
            n = n.getNext();
        }
        return n;
    }

    /** The comparison that directly follows a getY() call: the zero test's jump, or the push of 255/256 before an int comparison; else null. */
    private static AbstractInsnNode check(AbstractInsnNode getY) {
        AbstractInsnNode n = next(getY);
        if (n == null) return null;
        if (n.getOpcode() >= Opcodes.IFLT && n.getOpcode() <= Opcodes.IFLE) return n;
        if (n.getOpcode() != Opcodes.SIPUSH || (((IntInsnNode) n).operand != 255 && ((IntInsnNode) n).operand != 256)) return null;
        AbstractInsnNode jump = next(n);
        return jump != null && jump.getOpcode() >= Opcodes.IF_ICMPLT && jump.getOpcode() <= Opcodes.IF_ICMPLE ? n : null;
    }

    private static boolean hasCheck(MethodNode m, Names names) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (isGetY(in, names) && check(in) != null) return true;
        }
        return false;
    }

    private static boolean indexesByHeight(MethodNode m, Names names) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode c && c.desc.contains(")[") && (c.desc.endsWith("ExtendedBlockStorage;") || c.desc.endsWith("LevelChunkSection;"))) return true;
            if (!isGetY(in, names)) continue;
            AbstractInsnNode n = next(in);
            if (n == null) continue;
            int op = n.getOpcode();
            if (op >= Opcodes.IALOAD && op <= Opcodes.SALOAD) return true;
            AbstractInsnNode then = next(n);
            if (then == null) continue;
            if (op == Opcodes.ICONST_4 && (then.getOpcode() == Opcodes.ISHR || then.getOpcode() == Opcodes.IUSHR)) return true;
            if (op == Opcodes.BIPUSH && ((IntInsnNode) n).operand == 16 && then.getOpcode() == Opcodes.IDIV) return true;
        }
        return false;
    }

    private static int apply(ClassNode node, MethodNode m, Names names) {
        Frame<SourceValue>[] sources;
        Frame<BasicValue>[] types;
        try {
            sources = new Analyzer<>(new SourceInterpreter()).analyze(node.name, m);
            types = new Analyzer<>(new LevelHeight1165Pass.TypedInterpreter()).analyze(node.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        Set<Integer> placed = placedLocals(insns, sources, names);
        int n = 0;
        for (int i = 0; i < insns.length; i++) {
            if (!isGetY(insns[i], names) || sources[i] == null || types[i] == null) continue;
            AbstractInsnNode check = check(insns[i]);
            if (check == null || !isPlace(sources[i].getStack(sources[i].getStackSize() - 1), placed, names)) continue;
            InsnList load = level(node, m, types[i], names);
            if (load == null) continue;
            String helper = "bottom";
            if (check instanceof JumpInsnNode jump) {
                jump.setOpcode(jump.getOpcode() - Opcodes.IFLT + Opcodes.IF_ICMPLT);
            } else {
                helper = ((IntInsnNode) check).operand == 256 ? "top" : "lastY";
                m.instructions.remove(check);
            }
            load.add(new MethodInsnNode(Opcodes.INVOKESTATIC, names.helper, helper, "(Ljava/lang/Object;)I", false));
            m.instructions.insert(insns[i], load);
            n++;
        }
        if (n > 0) m.maxStack += 1;
        return n;
    }

    /** The locals that are an argument of a call on a level. */
    private static Set<Integer> placedLocals(AbstractInsnNode[] insns, Frame<SourceValue>[] frames, Names names) {
        Set<Integer> placed = new HashSet<>();
        for (int i = 0; i < insns.length; i++) {
            if (!(insns[i] instanceof MethodInsnNode c) || frames[i] == null || !names.levels.contains(c.owner)) continue;
            Type[] args = Type.getArgumentTypes(c.desc);
            for (int a = 0; a < args.length; a++) {
                if (args[a].getSort() != Type.OBJECT || !names.positions.contains(args[a].getInternalName())) continue;
                SourceValue v = frames[i].getStack(frames[i].getStackSize() - args.length + a);
                for (AbstractInsnNode s : v.insns) if (s.getOpcode() == Opcodes.ALOAD) placed.add(((VarInsnNode) s).var);
            }
        }
        return placed;
    }

    /** Whether the value getY() is asked of is a place in a level: such a local, or the answer of a level's or holder's own method. */
    private static boolean isPlace(SourceValue pos, Set<Integer> placed, Names names) {
        if (pos.insns.isEmpty()) return false;
        for (AbstractInsnNode s : pos.insns) {
            boolean ok = s.getOpcode() == Opcodes.ALOAD ? placed.contains(((VarInsnNode) s).var)
                    : s instanceof MethodInsnNode c && c.getOpcode() != Opcodes.INVOKESTATIC && (names.holders.contains(c.owner) || names.levels.contains(c.owner));
            if (!ok) return false;
        }
        return true;
    }

    /** Loads the level the method holds at the call: a level local, else a local that has one, else a level field, else this (searched at run time). */
    private static InsnList level(ClassNode node, MethodNode m, Frame<BasicValue> f, Names names) {
        boolean isStatic = (m.access & Opcodes.ACC_STATIC) != 0;
        boolean thisUsable = !isStatic && !m.name.equals("<init>");
        InsnList load = new InsnList();
        for (Set<String> kind : java.util.List.of(names.levels, names.holders)) {
            for (int s = isStatic ? 0 : 1; s < f.getLocals(); s++) {
                String t = LevelHeight1165Pass.objectType(f.getLocal(s));
                if (t == null || !kind.contains(t)) continue;
                load.add(new VarInsnNode(Opcodes.ALOAD, s));
                return load;
            }
        }
        if (!thisUsable) return null;
        load.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (FieldNode field : node.fields) {
            Type t = Type.getType(field.desc);
            if ((field.access & Opcodes.ACC_STATIC) != 0 || t.getSort() != Type.OBJECT || !names.levels.contains(t.getInternalName())) continue;
            load.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, field.name, field.desc));
            break;
        }
        return load;
    }
}
