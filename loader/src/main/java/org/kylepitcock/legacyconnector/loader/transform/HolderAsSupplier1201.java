package org.kylepitcock.legacyconnector.loader.transform;

import java.util.LinkedHashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * Forge 1.20.1's {@code Holder} was a {@code Supplier} ({@code get()} answered {@code value()}), so mods handed vanilla holders straight to code that keeps a
 * {@code Supplier}: {@code SoundEvents.UI_BUTTON_CLICK} (a {@code Holder.Reference}) stored in a {@code Supplier<SoundEvent>} field, passed to a method
 * taking one, returned as one. The verifier lets an interface-typed slot take any object, so the class loads; the later {@code get()} then throws
 * IncompatibleClassChangeError. A 1.21.1 holder is no {@code Supplier}: where such a value goes straight from the field read or call that produced it into
 * a {@code Supplier} slot (an argument, a field, the method's result), it is wrapped right after it is produced ({@code HolderCompat.supplier}: a supplier
 * of the holder's value; anything that is a {@code Supplier} already stays itself). A value that is copied or stored on the way is left alone, so a
 * {@code Holder} use of the same value elsewhere is untouched. The stack type between the two changes, so the class's frames are computed again (counted
 * as a migration).
 */
final class HolderAsSupplier1201 {
    private HolderAsSupplier1201() {}

    static final String SUPPLIER = "java/util/function/Supplier";
    private static final Set<String> HOLDERS = Set.of("net/minecraft/core/Holder", "net/minecraft/core/Holder$Reference", "net/minecraft/core/Holder$Direct");
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/HolderCompat";

    /** Wraps the qualifying holder values of every method of {@code node}; returns how many. */
    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode m : node.methods) changed += apply(node.name, m);
        return changed;
    }

    static int apply(String owner, MethodNode m) {
        if (m.instructions == null || m.instructions.size() == 0) return 0;
        boolean producer = false, slot = Type.getReturnType(m.desc).getDescriptor().equals("L" + SUPPLIER + ";");
        for (AbstractInsnNode i : m.instructions) {
            if (holderType(i) != null) producer = true;
            if (!slot && takesSupplier(i)) slot = true;
        }
        if (!producer || !slot) return 0;
        Frame<SourceValue>[] frames;
        try {
            frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0;
        }
        boolean returnsSupplier = Type.getReturnType(m.desc).getDescriptor().equals("L" + SUPPLIER + ";");
        Set<AbstractInsnNode> marked = new LinkedHashSet<>();
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int k = 0; k < insns.length; k++) {
            Frame<SourceValue> f = frames[k];
            if (f == null) continue;
            AbstractInsnNode i = insns[k];
            int top = f.getStackSize();
            if (i instanceof MethodInsnNode call) {
                Type[] args = Type.getArgumentTypes(call.desc);
                for (int a = 0; a < args.length; a++) {
                    if (!args[a].getDescriptor().equals("L" + SUPPLIER + ";")) continue;
                    mark(f.getStack(top - args.length + a), marked);
                }
            } else if (i instanceof FieldInsnNode put && (put.getOpcode() == Opcodes.PUTFIELD || put.getOpcode() == Opcodes.PUTSTATIC)
                    && put.desc.equals("L" + SUPPLIER + ";")) {
                mark(f.getStack(top - 1), marked);
            } else if (i.getOpcode() == Opcodes.ARETURN && returnsSupplier) {
                mark(f.getStack(top - 1), marked);
            }
        }
        for (AbstractInsnNode p : marked) {
            m.instructions.insert(p, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "supplier", "(Ljava/lang/Object;)Ljava/util/function/Supplier;", false));
        }
        return marked.size();
    }

    /** Every source of {@code value} is a holder-typed field read or call (not a copy, not a local): they are marked. */
    private static void mark(SourceValue value, Set<AbstractInsnNode> marked) {
        if (value == null || value.insns.isEmpty()) return;
        for (AbstractInsnNode v : value.insns) if (holderType(v) == null) return;
        marked.addAll(value.insns);
    }

    /** The holder type a field read or call produces, or null. */
    static String holderType(AbstractInsnNode i) {
        String desc = null;
        if (i instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.GETSTATIC || f.getOpcode() == Opcodes.GETFIELD)) desc = f.desc;
        else if (i instanceof MethodInsnNode c) desc = Type.getReturnType(c.desc).getDescriptor();
        if (desc == null || !desc.startsWith("L") || !desc.endsWith(";")) return null;
        String name = desc.substring(1, desc.length() - 1);
        return HOLDERS.contains(name) ? name : null;
    }

    private static boolean takesSupplier(AbstractInsnNode i) {
        if (i instanceof MethodInsnNode c) return c.desc.contains("L" + SUPPLIER + ";") && c.desc.indexOf("L" + SUPPLIER + ";") < c.desc.indexOf(')');
        return i instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC) && f.desc.equals("L" + SUPPLIER + ";");
    }
}
