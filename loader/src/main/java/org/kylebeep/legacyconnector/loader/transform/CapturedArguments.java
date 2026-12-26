package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A bound method reference ({@code handler::serializeNBT}) whose call was rewritten to a static helper of the layer: the helper takes the class the
 * table names ({@code ItemStackHandler}), the reference captured the mod's subclass, and {@code LambdaMetafactory} wants a captured argument's type
 * to be exactly the parameter's ("Type mismatch in captured lambda parameter", thrown where the reference is made: a mod's dragons could not be
 * created). The reference captures the helper's parameter type; the value on the stack is a subtype of it. Runs after every rewrite.
 */
final class CapturedArguments {
    private CapturedArguments() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode insn : m.instructions) {
                if (!(insn instanceof InvokeDynamicInsnNode indy) || !"java/lang/invoke/LambdaMetafactory".equals(indy.bsm.getOwner())
                        || indy.bsmArgs.length < 2 || !(indy.bsmArgs[1] instanceof Handle impl) || impl.getTag() != Opcodes.H_INVOKESTATIC
                        || !impl.getOwner().startsWith("legacyconnector/") && !impl.getOwner().startsWith("org/kylebeep/legacyconnector/")) continue;
                Type[] captured = Type.getArgumentTypes(indy.desc);
                Type[] params = Type.getArgumentTypes(impl.getDesc());
                if (captured.length > params.length) continue;
                boolean changed = false;
                for (int i = 0; i < captured.length; i++) {
                    if (captured[i].getSort() < Type.ARRAY || params[i].getSort() < Type.ARRAY || captured[i].equals(params[i])) continue;
                    captured[i] = params[i];
                    changed = true;
                }
                if (!changed) continue;
                indy.desc = Type.getMethodDescriptor(Type.getReturnType(indy.desc), captured);
                n++;
            }
        }
        return n;
    }
}
