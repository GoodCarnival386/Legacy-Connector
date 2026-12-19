package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mixin handler of a game method that returns a model location ({@code CallbackInfoReturnable<ModelResourceLocation>}): translated code sees 1.20.1's
 * model location as the layer's {@code LegacyModelResourceLocation} (a ResourceLocation), the game's method returns 1.21.1's unrelated record. Placebo's
 * handler of {@code BlockModelShaper.stateToModelLocation} cast {@code getReturnValue()} to the legacy class (ClassCastException inside the model
 * reload: the first resource reload failed, Minecraft rolled it back and NeoForge ran every mod's setup a second time) and would have handed back a
 * legacy location. In such a handler the value read from {@code getReturnValue()} becomes the legacy class and the value given to {@code
 * setReturnValue} the record ({@code ModelLocationCompat.fromReturnValue} / {@code toReturnValue}; other values pass through).
 */
final class ModelLocationReturns1201 {
    static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
    static final String LEGACY = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyModelResourceLocation";
    static final String COMPAT = "org/kylepitcock/legacyconnector/v1_20_1/migrate/ModelLocationCompat";

    private ModelLocationReturns1201() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.signature == null || !m.signature.contains("L" + CIR + "<L" + LEGACY + ";>;")) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode mi) || !mi.owner.equals(CIR)) continue;
                if (mi.name.equals("getReturnValue") && mi.desc.equals("()Ljava/lang/Object;")) {
                    MethodInsnNode conv = new MethodInsnNode(Opcodes.INVOKESTATIC, COMPAT, "fromReturnValue", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                    m.instructions.insert(mi, conv);
                    insn = conv;
                    n++;
                } else if (mi.name.equals("setReturnValue") && mi.desc.equals("(Ljava/lang/Object;)V")) {
                    m.instructions.insertBefore(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, COMPAT, "toReturnValue", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                    n++;
                }
            }
        }
        return n;
    }
}
