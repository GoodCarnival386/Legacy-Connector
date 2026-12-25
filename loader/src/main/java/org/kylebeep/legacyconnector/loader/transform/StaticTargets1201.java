package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.HostIndex;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.kylebeep.legacyconnector.loader.transform.mixin1201.InjectorCopy;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A handler whose target method is static in 1.21.1 (it was moved there, or became static): Mixin takes only a static handler, and refuses the whole target
 * class otherwise, in the middle of the game when that is when the class loads. A handler that never uses {@code this} becomes static; another one loses its
 * injector, so that the class loads.
 */
final class StaticTargets1201 implements Opcodes {
    private StaticTargets1201() {}

    static void apply(ClassNode node, List<String> targets, HostIndex game, List<String> notes) {
        for (MethodNode m : node.methods) {
            if ((m.access & (ACC_STATIC | ACC_ABSTRACT)) != 0 || m.visibleAnnotations == null) continue;
            AnnotationNode injector = null;
            for (AnnotationNode a : m.visibleAnnotations) if (InjectionRepair.isInjector(a.desc)) injector = a;
            if (injector == null || !allStatic(injector, targets, game)) continue;
            if (makeStatic(m)) {
                notes.add("Mixin " + node.name + "." + m.name + ": made static, the method it is injected into is static in 1.21.1");
            } else {
                m.visibleAnnotations = new ArrayList<>(m.visibleAnnotations);
                m.visibleAnnotations.remove(injector);
                m.access = m.access & ~(ACC_PUBLIC | ACC_PROTECTED) | ACC_PRIVATE;
                m.visibleParameterAnnotations = null;
                m.invisibleParameterAnnotations = null;
                notes.add("Mixin " + node.name + "." + m.name + ": injection dropped, the method it is injected into is static in 1.21.1 and the handler uses its object");
            }
        }
    }

    /** Whether every method the injector selects is known and static. */
    private static boolean allStatic(AnnotationNode injector, List<String> targets, HostIndex game) {
        boolean any = false;
        for (String selector : InjectorCopy.selectors(injector)) {
            String owner = null, name = selector;
            int semi = name.indexOf(';'), paren = name.indexOf('(');
            if (name.startsWith("L") && semi > 0 && (paren < 0 || semi < paren)) {
                owner = name.substring(1, semi);
                name = name.substring(semi + 1);
                paren = name.indexOf('(');
            }
            String desc = paren < 0 ? null : name.substring(paren);
            if (paren >= 0) name = name.substring(0, paren);
            for (String t : owner != null ? List.of(owner) : targets) {
                HostIndex.Lookup found = game.methods(t, name);
                if (found == null) return false;
                List<String> declared = desc == null ? found.declared() : found.declared().contains(desc) ? List.of(desc) : List.of();
                if (declared.isEmpty()) return false;
                for (String d : declared) if (!Boolean.TRUE.equals(game.isStatic(t, name, d))) return false;
                any = true;
            }
        }
        return any;
    }

    /** Moves the handler's variables down by the slot of {@code this}; false when the code reads or writes it. */
    static boolean makeStatic(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof VarInsnNode v && v.var == 0 || in instanceof IincInsnNode i && i.var == 0) return false;
        }
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof VarInsnNode v) v.var--;
            else if (in instanceof IincInsnNode i) i.var--;
            // a full frame lists the locals from the start, the others build on the descriptor
            else if (in instanceof FrameNode f && (f.type == F_FULL || f.type == F_NEW) && !f.local.isEmpty()) {
                f.local = new ArrayList<>(f.local);
                f.local.remove(0);
            }
        }
        if (m.localVariables != null) {
            m.localVariables.removeIf(v -> v.index == 0);
            m.localVariables.forEach(v -> v.index--);
        }
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        m.access |= ACC_STATIC;
        return true;
    }
}
