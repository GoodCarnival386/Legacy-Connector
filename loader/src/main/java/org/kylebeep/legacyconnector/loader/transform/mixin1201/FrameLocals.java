package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps a method's stack map frames right when a pass changes its receiver or parameters. A full (or expanded) frame lists the locals from the start,
 * {@code this} and the parameters first; the other kinds build on the descriptor. A full frame left as it was, the class writer derives the following
 * frames from a wrong start, and the class cannot even be read ({@code ArrayIndexOutOfBoundsException} in {@code readStackMapFrame}).
 * <p>Entries are counted, not slots: a {@code long} or {@code double} is one entry, and so is each parameter.</p>
 */
public final class FrameLocals {
    private FrameLocals() {}

    /** Removes {@code count} entries from {@code index} on (the receiver at 0, or parameters) in every full frame. */
    public static void drop(MethodNode method, int index, int count) {
        for (AbstractInsnNode in : method.instructions) {
            if (!(in instanceof FrameNode f) || f.type != Opcodes.F_NEW && f.type != Opcodes.F_FULL || f.local == null || f.local.size() <= index) continue;
            List<Object> locals = new ArrayList<>(f.local);
            locals.subList(index, Math.min(index + count, locals.size())).clear();
            f.local = locals;
        }
    }

    /** Adds an entry at {@code index} (a new parameter of the class {@code type}, an internal name or a frame constant) in every full frame. */
    public static void insert(MethodNode method, int index, Object type) {
        for (AbstractInsnNode in : method.instructions) {
            if (!(in instanceof FrameNode f) || f.type != Opcodes.F_NEW && f.type != Opcodes.F_FULL || f.local == null || f.local.size() < index) continue;
            List<Object> locals = new ArrayList<>(f.local);
            locals.add(index, type);
            f.local = locals;
        }
    }

    public static boolean hasFrames(MethodNode method) {
        for (AbstractInsnNode in : method.instructions) if (in instanceof FrameNode) return true;
        return false;
    }
}
