package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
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
 * MOD-SPECIFIC FIX (BuildCraft 3.1.x for Minecraft 1.2.5, client build), kept isolated so it is easy to remove: {@code PersistentWorld} keeps the pipes of
 * a world by position, one table per {@code CoreProxy.getHash(world)}, and the client build answers 0 for every world, because its game had one. Here the
 * client's world and the integrated server's are two, so each side's pipe pushed the other's out of the table and a tile entity could get the other
 * side's pipe. The key becomes the side, and the table's methods are synchronized: both threads use the class, which also remembers the world asked for last.
 */
public final class BuildCraftWorlds125 {
    private static final String HELPER = "org/kylebeep/legacyconnector/compat/mods/buildcraft/WorldSides";

    private BuildCraftWorlds125() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version.family() != LegacyVersion.V1_7_10) return 0;
        if (node.name.equals("buildcraft/core/PersistentWorld")) return lock(node);
        return node.name.equals("buildcraft/core/CoreProxy") ? sides(node) : 0;
    }

    private static int lock(ClassNode node) {
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_SYNCHRONIZED)) != 0) continue;
            m.access |= Opcodes.ACC_SYNCHRONIZED;
            changed++;
        }
        return changed;
    }

    /** Only the build whose answer is always 0; the server's knows several worlds. */
    private static int sides(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (!m.name.equals("getHash") || (m.access & Opcodes.ACC_STATIC) == 0 || Type.getReturnType(m.desc) != Type.LONG_TYPE
                    || Type.getArgumentTypes(m.desc).length != 1 || !answersZero(m)) continue;
            InsnList code = new InsnList();
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
            code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "of", "(Ljava/lang/Object;)J", false));
            code.add(new InsnNode(Opcodes.LRETURN));
            m.instructions = code;
            m.localVariables = null;
            m.maxStack = 2;
            m.maxLocals = 1;
            return 1;
        }
        return 0;
    }

    private static boolean answersZero(MethodNode m) {
        int seen = 0;
        for (AbstractInsnNode insn : m.instructions) {
            if (insn.getOpcode() < 0) continue;
            if (insn.getOpcode() != (seen == 0 ? Opcodes.LCONST_0 : Opcodes.LRETURN)) return false;
            seen++;
        }
        return seen == 2;
    }
}
