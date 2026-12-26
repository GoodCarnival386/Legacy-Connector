package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Forward stage Y0: Forge 1.13.2 posted LeftClickBlock only when a click on a block started. From 1.14.4 on, and in NeoForge, it also comes
 * when the click is aborted or done and on every tick it is held: a 1.13.2 handler returns at once for those. Runs after the class renames.
 */
final class LeftClick1132Pass {
    private static final String EVENT = "net/neoforged/neoforge/event/entity/player/PlayerInteractEvent$LeftClickBlock";
    private static final String ACTION = EVENT + "$Action";

    private LeftClick1132Pass() {}

    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode method : node.methods) {
            if (!method.desc.equals("(L" + EVENT + ";)V") || method.instructions.size() == 0 || !subscribes(method)) continue;
            LabelNode start = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, (method.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1));
            guard.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, EVENT, "getAction", "()L" + ACTION + ";", false));
            guard.add(new FieldInsnNode(Opcodes.GETSTATIC, ACTION, "START", "L" + ACTION + ";"));
            guard.add(new JumpInsnNode(Opcodes.IF_ACMPEQ, start));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(start);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            guard.add(new InsnNode(Opcodes.NOP)); // the method's first instruction may have a frame of its own
            method.instructions.insert(guard);
            method.maxStack = Math.max(method.maxStack, 2);
            changed++;
        }
        return changed;
    }

    private static boolean subscribes(MethodNode method) {
        return method.visibleAnnotations != null && method.visibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/SubscribeEvent;"));
    }
}
