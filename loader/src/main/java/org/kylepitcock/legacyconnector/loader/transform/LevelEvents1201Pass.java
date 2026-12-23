package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Level events keep the numbers of the mod's version inside its code (runtime {@code v1_20_1/migrate/LevelEvents1201} lists what changed). Every
 * {@code levelEvent} call of a level goes through the runtime, which knows 1.21.1's number and data; a mod's own {@code levelEvent} override (a level that
 * wraps another one) gets the game's event translated back at its head, so what it compares, sends or hands on is what it was written for. A table row
 * cannot do this: it leaves a call on the mod's own level class alone, and the override behind it would translate what never was translated.
 */
final class LevelEvents1201Pass implements Opcodes {
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LevelEvents1201";
    private static final String ACCESSOR = "net/minecraft/world/level/LevelAccessor";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String PLAIN = "(I" + POS + "I)V", WITH_PLAYER = "(" + PLAYER + "I" + POS + "I)V";

    private LevelEvents1201Pass() {}

    /** Rewrites the calls and overrides of {@code node}; answers how many. {@code before120}: the mod's version is 1.19.2 or older. */
    static int apply(ClassNode node, Mc1201Hierarchy hierarchy, boolean before120) {
        int changes = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call) || !isLevelEvent(call.name, call.desc) || !isLevel(call.owner, hierarchy)) continue;
                if (call.getOpcode() == INVOKESPECIAL) {
                    superCall(m, call, before120);
                } else {
                    m.instructions.insertBefore(call, flag(before120));
                    m.instructions.set(call, new MethodInsnNode(INVOKESTATIC, HELPER, "levelEvent", "(L" + ACCESSOR + ";" + call.desc.substring(1).replace(")V", "Z)V"), false));
                    m.maxStack++;
                }
                changes++;
            }
            if ((m.access & (ACC_STATIC | ACC_ABSTRACT)) == 0 && isLevelEvent(m.name, m.desc) && isLevel(node.name, hierarchy)) {
                override(m, before120);
                changes++;
            }
        }
        return changes;
    }

    private static boolean isLevelEvent(String name, String desc) {
        return name.equals("levelEvent") && (desc.equals(PLAIN) || desc.equals(WITH_PLAYER));
    }

    private static boolean isLevel(String owner, Mc1201Hierarchy hierarchy) {
        return owner.equals(ACCESSOR) || hierarchy.isSubclassOf(owner, ACCESSOR);
    }

    /** {@code super.levelEvent(...)}: the arguments become the game's, the call stays. */
    private static void superCall(MethodNode m, MethodInsnNode call, boolean before120) {
        int data = m.maxLocals, pos = data + 1, type = data + 2;
        m.maxLocals += 3;
        InsnList l = new InsnList();
        l.add(new VarInsnNode(ISTORE, data));
        l.add(new VarInsnNode(ASTORE, pos));
        l.add(new VarInsnNode(ISTORE, type));
        l.add(new VarInsnNode(ALOAD, 0));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(flag(before120));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "gameType", "(L" + ACCESSOR + ";IIZ)I", false));
        l.add(new VarInsnNode(ALOAD, pos));
        l.add(new VarInsnNode(ALOAD, 0));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "gameData", "(L" + ACCESSOR + ";II)I", false));
        m.instructions.insertBefore(call, l);
        m.maxStack += 3;
    }

    /** The head of a mod's override: number and data as the mod's version had them. */
    private static void override(MethodNode m, boolean before120) {
        int type = m.desc.equals(PLAIN) ? 1 : 2, data = type + 2;
        InsnList l = new InsnList();
        l.add(new VarInsnNode(ALOAD, 0));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(new VarInsnNode(ILOAD, data));
        l.add(flag(before120));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "modData", "(L" + ACCESSOR + ";IIZ)I", false));
        l.add(new VarInsnNode(ISTORE, data));
        l.add(new VarInsnNode(ILOAD, type));
        l.add(flag(before120));
        l.add(new MethodInsnNode(INVOKESTATIC, HELPER, "modType", "(IZ)I", false));
        l.add(new VarInsnNode(ISTORE, type));
        m.instructions.insert(l);
        m.maxStack = Math.max(m.maxStack, 4);
    }

    private static InsnNode flag(boolean value) {
        return new InsnNode(value ? ICONST_1 : ICONST_0);
    }
}
