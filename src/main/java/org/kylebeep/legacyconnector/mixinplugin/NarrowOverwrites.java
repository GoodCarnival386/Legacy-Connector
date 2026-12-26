package org.kylebeep.legacyconnector.mixinplugin;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A method that an old mod's access transformer widened and another mod's mixin replaces with the access the game gave it (a {@code private @Overwrite}, or a private
 * method of the same name and shape without the annotation, which Mixin merges over it and checks alike). Mixin
 * refuses a replacement narrower than its target ({@code MixinPreProcessorStandard.conformVisibility}: "cannot reduce visibility"), and the game stops: Mantle
 * makes {@code FlowingFluid.canPassThrough} protected, Lithium overwrites it as private. The method has the narrower access while the mixins apply and its
 * wider one again afterwards, so the replacement stands and the old mod still reaches the method.
 */
final class NarrowOverwrites {
    private static final int VISIBILITY = Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE;

    /** Class to method ({@code name + desc}) to the access it had; classes are transformed on several threads. */
    private final Map<String, Map<String, Integer>> narrowed = new ConcurrentHashMap<>();

    /** Before the mixins of {@code target} apply. */
    void prepare(ClassNode target, Collection<ClassNode> mixins) {
        Map<String, Integer> before = new HashMap<>();
        for (ClassNode mixin : mixins) {
            for (MethodNode own : mixin.methods) {
                if (!ReplacedTargets.merged(own)) continue;
                for (MethodNode m : target.methods) {
                    if (!m.name.equals(own.name) || !m.desc.equals(own.desc) || rank(own.access) >= rank(m.access)) continue;
                    before.putIfAbsent(m.name + m.desc, m.access & VISIBILITY);
                    m.access = m.access & ~VISIBILITY | own.access & VISIBILITY;
                }
            }
        }
        if (before.isEmpty()) narrowed.remove(target.name);
        else narrowed.put(target.name, before);
    }

    /** After they applied: the method may be another node now. */
    void restore(ClassNode target) {
        Map<String, Integer> before = narrowed.remove(target.name);
        if (before == null) return;
        for (MethodNode m : target.methods) {
            Integer access = before.get(m.name + m.desc);
            if (access != null && rank(access) > rank(m.access)) m.access = m.access & ~VISIBILITY | access;
        }
    }

    /** Mixin's order: private, protected, package, public ({@code Bytecode.Visibility}). */
    static int rank(int access) {
        if ((access & Opcodes.ACC_PUBLIC) != 0) return 3;
        if ((access & Opcodes.ACC_PRIVATE) != 0) return 0;
        return (access & Opcodes.ACC_PROTECTED) != 0 ? 1 : 2;
    }
}
