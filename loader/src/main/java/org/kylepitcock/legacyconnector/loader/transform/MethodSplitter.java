package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodTooLargeException;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.CodeSizeEvaluator;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Keeps a method that grew past the JVM's 64 KB while it was translated. A mod that registers hundreds of recipes in one method is close to the limit
 * already, and the conversions the translation adds to each call push it over: the class could not be written and the whole mod was lost. Runs of whole
 * statements are moved, in order, into private static methods of the class.
 *
 * <p>Only what can be moved without a change of behaviour is: straight code (no jump, no jump target, no stack map frame, no exception range) that starts and
 * ends with an empty stack, whose variables from outside are only read and have a known type, and whose own variables nothing after it reads. Where that
 * is not enough the method is left too large, and the writer reports it as before.</p>
 */
final class MethodSplitter {
    private static final int LIMIT = 65535, TARGET = 60000, PART = 24000, WORTH = 200;
    /** No instruction except a switch takes more than 6 bytes: a shorter method cannot reach the limit. */
    private static final int FEWEST_INSTRUCTIONS = 10000;

    /** Bounds the search in a method whose statements all depend on each other. */
    private static final int MOST_FAILURES = 2000;

    private MethodSplitter() {}

    /** Splits the class's methods that cannot be written; returns the number of methods split. */
    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode m : List.copyOf(node.methods)) {
            if (m.instructions == null || m.instructions.size() < FEWEST_INSTRUCTIONS || size(m) <= LIMIT || !tooLarge(m)) continue;
            if (split(node, m)) changed++;
        }
        return changed;
    }

    private static int size(MethodNode m) {
        CodeSizeEvaluator size = new CodeSizeEvaluator(null);
        m.accept(size);
        return size.getMaxSize();
    }

    /** The evaluator's size is an upper bound; the writer knows. */
    private static boolean tooLarge(MethodNode m) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "too/Large", null, "java/lang/Object", null);
        m.accept(writer);
        try {
            writer.toByteArray();
            return false;
        } catch (MethodTooLargeException e) {
            return true;
        }
    }

    /** Marks a reference whose class is not known (null, an array element, two classes that meet). */
    private static final BasicValue UNKNOWN = new BasicValue(Type.getObjectType("java/lang/Object"));

    /** {@link BasicInterpreter} that keeps the classes of references. */
    private static final class Types extends BasicInterpreter {
        Types() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            if (type == null || type.getSort() < Type.ARRAY) return super.newValue(type);
            String name = type.getInternalName();
            return name.equals("null") || name.equals("java/lang/Object") ? UNKNOWN : new BasicValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            return a.isReference() && b.isReference() ? UNKNOWN : BasicValue.UNINITIALIZED_VALUE;
        }
    }

    static boolean split(ClassNode node, MethodNode m) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 && (node.version & 0xFFFF) < Opcodes.V1_8) return false; // no methods with code there
        MethodMaximums.raise(m);
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new Types()).analyze(node.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return false;
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        boolean[] barrier = barriers(node, m, insns);
        int excess = size(m) - TARGET;
        List<Part> parts = new ArrayList<>();
        int start = 0, failures = 0;
        while (start < insns.length && excess > 0 && failures < MOST_FAILURES) {
            boolean possible = !barrier[start] && empty(frames[start]);
            Part part = possible ? longest(insns, frames, barrier, start) : null;
            if (part == null) {
                if (possible) failures++;
                start++;
                continue;
            }
            parts.add(part);
            excess -= part.size;
            start = part.end;
        }
        if (parts.isEmpty()) return false;
        Set<String> names = new HashSet<>();
        for (MethodNode other : node.methods) names.add(other.name);
        int number = 0;
        for (Part part : parts) {
            String name;
            do {
                name = "mcc$part" + number++ + "$" + m.name.replaceAll("[<>]", "");
            } while (!names.add(name));
            move(node, m, insns, frames[part.start], part, name);
        }
        dropLostLines(m);
        // names and lines of what moved: the variable table points at labels that are in another method now
        m.localVariables = null;
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        return true;
    }

    /** Statements {@code [start, end)} of the method, with the outer variables they read and the ones they set. */
    private record Part(int start, int end, int size, Map<Integer, Type> reads, Set<Integer> sets) {}

    private static boolean empty(Frame<BasicValue> frame) {
        return frame != null && frame.getStackSize() == 0;
    }

    private static boolean[] barriers(ClassNode node, MethodNode m, AbstractInsnNode[] insns) {
        Set<LabelNode> targets = new HashSet<>();
        for (AbstractInsnNode in : insns) {
            if (in instanceof JumpInsnNode j) targets.add(j.label);
            else if (in instanceof TableSwitchInsnNode s) {
                targets.add(s.dflt);
                targets.addAll(s.labels);
            } else if (in instanceof LookupSwitchInsnNode s) {
                targets.add(s.dflt);
                targets.addAll(s.labels);
            }
        }
        boolean[] out = new boolean[insns.length];
        for (int i = 0; i < insns.length; i++) {
            int op = insns[i].getOpcode();
            out[i] = insns[i] instanceof FrameNode || insns[i] instanceof LabelNode l && targets.contains(l) || insns[i] instanceof JumpInsnNode
                    || op >= Opcodes.RET && op <= Opcodes.RETURN || op == Opcodes.ATHROW || op == Opcodes.MONITORENTER || op == Opcodes.MONITOREXIT
                    // a final field is set by the initializer itself only
                    || insns[i] instanceof FieldInsnNode f && (op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC) && isFinal(node, f);
        }
        if (m.tryCatchBlocks != null) {
            for (TryCatchBlockNode t : m.tryCatchBlocks) {
                for (int i = m.instructions.indexOf(t.start), end = m.instructions.indexOf(t.end); i <= end && i < insns.length; i++) out[i] = true;
                out[m.instructions.indexOf(t.handler)] = true;
            }
        }
        if (m.name.equals("<init>")) {
            // nothing before the call of the other constructor
            for (int i = 0; i < insns.length; i++) {
                out[i] = true;
                if (insns[i] instanceof MethodInsnNode c && c.name.equals("<init>") && (c.owner.equals(node.superName) || c.owner.equals(node.name))) break;
            }
        }
        return out;
    }

    private static boolean isFinal(ClassNode node, FieldInsnNode f) {
        return f.owner.equals(node.name) && node.fields.stream().anyMatch(x -> x.name.equals(f.name) && x.desc.equals(f.desc) && (x.access & Opcodes.ACC_FINAL) != 0);
    }

    private static Part longest(AbstractInsnNode[] insns, Frame<BasicValue>[] frames, boolean[] barrier, int start) {
        CodeSizeEvaluator size = new CodeSizeEvaluator(null);
        Map<Integer, Type> reads = new TreeMap<>();
        Set<Integer> sets = new HashSet<>();
        Part best = null;
        for (int i = start; i < insns.length && !barrier[i]; i++) {
            AbstractInsnNode in = insns[i];
            int var = variable(in);
            if (var >= 0) {
                boolean store = in.getOpcode() >= Opcodes.ISTORE && in.getOpcode() <= Opcodes.ASTORE;
                if (!store && !sets.contains(var)) {
                    // changed in place: the change would be lost
                    if (in instanceof IincInsnNode) break;
                    BasicValue value = frames[start].getLocal(var);
                    if (value == null || value.getType() == null || value.equals(UNKNOWN)) break;
                    reads.put(var, value.getType());
                }
                if (store) {
                    if (reads.containsKey(var)) break; // one slot, two variables: not worth the bookkeeping
                    sets.add(var);
                    if (in.getOpcode() == Opcodes.LSTORE || in.getOpcode() == Opcodes.DSTORE) sets.add(var + 1);
                }
            }
            if (in.getOpcode() >= 0) in.accept(size);
            if (size.getMaxSize() > PART) break;
            int end = i + 1;
            if (in.getOpcode() < 0 || end >= insns.length || !empty(frames[end]) || size.getMaxSize() < WORTH || slots(reads) > 200) continue;
            if (unused(insns, barrier, start, end, sets)) best = new Part(start, end, size.getMaxSize(), Map.copyOf(reads), Set.copyOf(sets));
        }
        return best;
    }

    private static int slots(Map<Integer, Type> reads) {
        return reads.values().stream().mapToInt(Type::getSize).sum();
    }

    private static int variable(AbstractInsnNode in) {
        return in instanceof VarInsnNode v ? v.var : in instanceof IincInsnNode i ? i.var : -1;
    }

    /**
     * Whether the rest of the method does without the variables set in {@code [start, end)}: the next use is a new value in the same straight code, or
     * there is no other use and no later stack map frame that could still list them.
     */
    private static boolean unused(AbstractInsnNode[] insns, boolean[] barrier, int start, int end, Set<Integer> sets) {
        Set<Integer> open = new HashSet<>(sets);
        for (int i = end; i < insns.length && !open.isEmpty() && !barrier[i]; i++) {
            int var = variable(insns[i]);
            if (var < 0) continue;
            boolean store = insns[i].getOpcode() >= Opcodes.ISTORE && insns[i].getOpcode() <= Opcodes.ASTORE;
            boolean wide = insns[i].getOpcode() == Opcodes.LSTORE || insns[i].getOpcode() == Opcodes.DSTORE;
            if (!store && open.contains(var)) return false;
            if (store) {
                open.remove(var);
                if (wide) open.remove(var + 1);
            }
        }
        if (open.isEmpty()) return true;
        for (int i = 0; i < insns.length; i++) {
            if (i >= start && i < end) continue;
            if (i >= end && insns[i] instanceof FrameNode) return false;
            if (open.contains(variable(insns[i]))) return false;
        }
        return true;
    }

    /** Line numbers whose label stayed in the other method. */
    private static void dropLostLines(MethodNode m) {
        Set<LabelNode> labels = new HashSet<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof LabelNode l) labels.add(l);
        for (AbstractInsnNode in : m.instructions.toArray()) if (in instanceof LineNumberNode l && !labels.contains(l.start)) m.instructions.remove(in);
    }

    private static void move(ClassNode node, MethodNode m, AbstractInsnNode[] insns, Frame<BasicValue> before, Part part, String name) {
        Map<Integer, Integer> slots = new TreeMap<>();
        StringBuilder desc = new StringBuilder("(");
        InsnList call = new InsnList();
        int next = 0;
        for (var read : new TreeMap<>(part.reads).entrySet()) {
            Type type = read.getValue();
            slots.put(read.getKey(), next);
            next += type.getSize();
            desc.append(type.getDescriptor());
            call.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), read.getKey()));
        }
        // the part's own variables keep their distance, so that a long stays in two slots
        int own = next - part.sets.stream().mapToInt(Integer::intValue).min().orElse(0);
        desc.append(")V");
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, name, desc.toString(), itf));
        m.instructions.insertBefore(insns[part.start], call);
        MethodNode out = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name, desc.toString(), null, null);
        for (int i = part.start; i < part.end; i++) {
            AbstractInsnNode in = insns[i];
            m.instructions.remove(in);
            if (in instanceof VarInsnNode v) v.var = slots.getOrDefault(v.var, v.var + own);
            else if (in instanceof IincInsnNode c) c.var = slots.getOrDefault(c.var, c.var + own);
            out.instructions.add(in);
        }
        out.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        dropLostLines(out);
        out.maxStack = m.maxStack;
        out.maxLocals = next;
        MethodMaximums.raise(out);
        node.methods.add(out);
    }
}
