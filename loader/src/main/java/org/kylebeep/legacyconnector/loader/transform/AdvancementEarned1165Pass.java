package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge up to 1.16.5 posted {@code AdvancementEvent} only when a player earned an advancement. The class of that name today is the parent of the
 * earn event and of the progress event (every criterion granted or revoked), so a legacy listener ran several times for one advancement: a mod
 * that shows "slot unlocked" on it showed it twice. A method taking the parent class returns at once unless the event is the earned one.
 */
final class AdvancementEarned1165Pass {
    private static final String EVENT = "net/neoforged/neoforge/event/entity/player/AdvancementEvent";
    private static final String EARNED = EVENT + "$AdvancementEarnEvent";

    private AdvancementEarned1165Pass() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!m.desc.equals("(L" + EVENT + ";)V") || m.instructions.size() == 0) continue;
            LabelNode earned = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1));
            guard.add(new TypeInsnNode(Opcodes.INSTANCEOF, EARNED));
            guard.add(new JumpInsnNode(Opcodes.IFNE, earned));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(earned);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            guard.add(new InsnNode(Opcodes.NOP)); // the method may begin with a jump target of its own, which has its own frame
            m.instructions.insert(guard);
            m.maxStack = Math.max(m.maxStack, 1);
            n++;
        }
        return n;
    }
}
