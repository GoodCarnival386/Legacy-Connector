package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Keeps a class of both sides linkable on a dedicated server. The verifier loads a value's class when the value goes where another class (not an interface) is
 * declared; for a client class ({@code Minecraft.level} is a ClientLevel) a dedicated server refuses that, and the whole class fails at its first use.
 * Translation adds such checks where the original code had none:
 * <ul>
 * <li>a computed frame types a variable by its values, javac by its declaration: {@code LevelAccessor l = client ? mc.level : level} got the frame type Level;</li>
 * <li>a bound reference ({@code mc.player::hasEffect}) whose method became a static helper captures the helper's parameter type, not LocalPlayer.</li>
 * </ul>
 * The frame says Object there, and a {@code CHECKCAST} names the expected type where a value is used: neither loads anything when the class is linked. The cast
 * never fails: the verifier accepted the value for that class before.
 */
final class ClientClassLinks1201 {
    private static final String OBJECT = "java/lang/Object";

    /** What the pass asks about a class (internal names). */
    interface Classes {
        /** Whether loading the class loads a client class of the game: it is one, or extends one. */
        boolean needsClient(String name);

        /** Whether it is an interface; null when unknown. */
        Boolean isInterface(String name);

        boolean isSubclassOf(String name, String ancestor);
    }

    private ClientClassLinks1201() {}

    static Classes of(Mc1201Hierarchy h) {
        return new Classes() {
            @Override
            public boolean needsClient(String name) {
                return h.needsClientClass(name);
            }

            @Override
            public Boolean isInterface(String name) {
                return h.exactInterface(name);
            }

            @Override
            public boolean isSubclassOf(String name, String ancestor) {
                return h.isSubclassOf(name, ancestor);
            }
        };
    }

    static boolean isClientClass(String name) {
        return name.startsWith("net/minecraft/client/") || name.startsWith("com/mojang/blaze3d/") || name.startsWith("com/mojang/realmsclient/");
    }

    /** The class without the avoidable checks; the same array when it has none. */
    static byte[] free(byte[] bytes, Classes classes) {
        if (!namesClientClass(bytes)) return bytes;
        ClassReader reader = new ClassReader(bytes);
        ClassNode node = new ClassNode();
        try {
            // a client class itself: a dedicated server never links it
            if (classes.needsClient(reader.getSuperName())) return bytes;
            reader.accept(node, ClassReader.EXPAND_FRAMES);
            boolean changed = false;
            for (MethodNode m : node.methods) if (m.instructions.size() > 0) changed |= new Body(node.name, m, classes).free();
            if (!changed) return bytes;
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        } catch (RuntimeException e) {
            return bytes; // a body past the 64 KB limit with the casts, or code the analysis cannot read: as it was
        }
    }

    private static final byte[][] CLIENT_PACKAGES = java.util.Arrays.stream(new String[] {"net/minecraft/client/", "com/mojang/blaze3d/", "com/mojang/realmsclient/"})
            .map(p -> p.getBytes(java.nio.charset.StandardCharsets.US_ASCII)).toArray(byte[][]::new);

    /** Whether the class file mentions a client class at all (a class entry or a descriptor); most do not and are not read again. */
    private static boolean namesClientClass(byte[] bytes) {
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] != 'n' && bytes[i] != 'c') continue;
            for (byte[] p : CLIENT_PACKAGES) {
                if (i + p.length <= bytes.length && java.util.Arrays.equals(bytes, i, i + p.length, p, 0, p.length)) return true;
            }
        }
        return false;
    }

    /** A reference value; {@code was} is its class when a frame that says Object hides it. */
    private static final class Ref extends BasicValue {
        final String was;

        Ref(Type type, String was) {
            super(type);
            this.was = was;
        }
    }

    private static final class Body extends BasicInterpreter {
        private static final BasicValue NULL = new Ref(Type.getObjectType("null"), null);
        private final MethodNode m;
        private final Classes classes;
        private final String owner;
        /** Frame entries that become Object: index in {@code local}, or {@code -1 - index} in {@code stack}, to the class the frame had. */
        private final Map<FrameNode, Map<Integer, String>> widened = new IdentityHashMap<>();
        /** Casts in front of an instruction: how deep the operand lies on the stack (0 = top), to its class. */
        private final Map<AbstractInsnNode, TreeMap<Integer, String>> casts = new IdentityHashMap<>();
        private final Map<AbstractInsnNode, List<BasicValue>> operands = new IdentityHashMap<>();
        private boolean again;

        Body(String owner, MethodNode m, Classes classes) {
            super(Opcodes.ASM9);
            this.owner = owner;
            this.m = m;
            this.classes = classes;
        }

        boolean free() {
            try {
                do {
                    again = false;
                    casts.clear();
                    operands.clear();
                    run();
                } while (again);
            } catch (AnalyzerException e) {
                return false;
            }
            if (widened.isEmpty() && casts.isEmpty()) return false;
            widened.forEach((frame, entries) -> {
                if (frame.local != null) frame.local = new ArrayList<>(frame.local);
                if (frame.stack != null) frame.stack = new ArrayList<>(frame.stack);
                for (int k : entries.keySet()) {
                    if (k >= 0) frame.local.set(k, OBJECT);
                    else frame.stack.set(-1 - k, OBJECT);
                }
            });
            int base = m.maxLocals;
            for (var e : casts.entrySet()) cast(e.getKey(), e.getValue(), operands.get(e.getKey()), base);
            return true;
        }

        /** Parks the operands above the deepest one to cast, casts it, and loads the others back, each with its own cast. */
        private void cast(AbstractInsnNode in, TreeMap<Integer, String> depths, List<BasicValue> values, int base) {
            InsnList before = new InsnList();
            int deepest = depths.lastKey(), slot = base;
            int[] slots = new int[deepest];
            for (int d = 0; d < deepest; d++) {
                Type t = values.get(values.size() - 1 - d).getType();
                slots[d] = slot;
                slot += t.getSize();
                before.add(new VarInsnNode(t.getOpcode(Opcodes.ISTORE), slots[d]));
            }
            before.add(new TypeInsnNode(Opcodes.CHECKCAST, depths.get(deepest)));
            for (int d = deepest - 1; d >= 0; d--) {
                before.add(new VarInsnNode(values.get(values.size() - 1 - d).getType().getOpcode(Opcodes.ILOAD), slots[d]));
                if (depths.containsKey(d)) before.add(new TypeInsnNode(Opcodes.CHECKCAST, depths.get(d)));
            }
            m.instructions.insertBefore(in, before);
            m.maxLocals = Math.max(m.maxLocals, slot);
        }

        /** The class to cast the value to before it goes where {@code to} is declared, or null when the check loads no client class. */
        private String castFor(BasicValue v, String to) {
            if (!(v instanceof Ref ref) || to == null || to.equals(OBJECT) || to.startsWith("[")) return null;
            String from = ref.was != null ? ref.was : v.getType().getSort() == Type.OBJECT ? v.getType().getInternalName() : null;
            if (from == null || v == NULL || from.equals(to) && ref.was == null) return null;
            Boolean itf = classes.isInterface(to);
            // an interface is not checked, only loaded; a value may be passed as one it does not have, so the cast must be known to hold
            if (Boolean.TRUE.equals(itf)) return isClientClass(to) && classes.isSubclassOf(from, to) ? to : null;
            if (ref.was != null) return to;
            if (itf == null) return null;
            return isClientClass(to) || classes.needsClient(from) ? to : null;
        }

        private void operand(AbstractInsnNode in, List<? extends BasicValue> all, int index, String to) {
            String cast = castFor(all.get(index), to);
            if (cast == null) return;
            casts.computeIfAbsent(in, k -> new TreeMap<>()).put(all.size() - 1 - index, cast);
            operands.put(in, new ArrayList<>(all));
        }

        private void run() throws AnalyzerException {
            Frame<BasicValue> now = new Frame<>(m.maxLocals, m.maxStack);
            for (int i = 0; i < m.maxLocals; i++) now.setLocal(i, BasicValue.UNINITIALIZED_VALUE);
            int slot = 0;
            if ((m.access & Opcodes.ACC_STATIC) == 0) now.setLocal(slot++, newValue(Type.getObjectType(owner)));
            for (Type t : Type.getArgumentTypes(m.desc)) {
                now.setLocal(slot, newValue(t));
                slot += t.getSize();
            }
            Map<LabelNode, List<TryCatchBlockNode>> opens = new HashMap<>(), closes = new HashMap<>();
            for (TryCatchBlockNode t : m.tryCatchBlocks) {
                opens.computeIfAbsent(t.start, k -> new ArrayList<>()).add(t);
                closes.computeIfAbsent(t.end, k -> new ArrayList<>()).add(t);
            }
            List<TryCatchBlockNode> open = new ArrayList<>();
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof LabelNode l) {
                    open.addAll(opens.getOrDefault(l, List.of()));
                    open.removeAll(closes.getOrDefault(l, List.of()));
                } else if (in instanceof FrameNode f) {
                    if (f.type != Opcodes.F_NEW) throw new AnalyzerException(in, "compressed frame");
                    flow(now, f, true);
                    now = declared(f);
                }
                if (in.getOpcode() < 0 || now == null) continue;
                for (TryCatchBlockNode t : open) flow(now, frameAt(t.handler), false);
                now.execute(in, this);
                int op = in.getOpcode();
                if (in instanceof JumpInsnNode j) {
                    if (op == Opcodes.JSR) throw new AnalyzerException(in, "subroutine");
                    flow(now, branch(j.label), true);
                    if (op == Opcodes.GOTO) now = null;
                } else if (in instanceof TableSwitchInsnNode t) {
                    flow(now, branch(t.dflt), true);
                    for (LabelNode l : t.labels) flow(now, branch(l), true);
                    now = null;
                } else if (in instanceof LookupSwitchInsnNode t) {
                    flow(now, branch(t.dflt), true);
                    for (LabelNode l : t.labels) flow(now, branch(l), true);
                    now = null;
                } else if (op >= Opcodes.IRETURN && op <= Opcodes.RETURN || op == Opcodes.ATHROW) now = null;
            }
        }

        /** The frame of a branch target; a class file without one there is of an age the old verifier reads. */
        private static FrameNode branch(AbstractInsnNode label) throws AnalyzerException {
            FrameNode f = frameAt(label);
            if (f == null) throw new AnalyzerException(label, "no frame at a branch target");
            return f;
        }

        private static FrameNode frameAt(AbstractInsnNode label) {
            for (AbstractInsnNode in = label; in != null && in.getOpcode() < 0; in = in.getNext()) if (in instanceof FrameNode f) return f;
            return null;
        }

        private Frame<BasicValue> declared(FrameNode f) {
            Frame<BasicValue> frame = new Frame<>(m.maxLocals, m.maxStack);
            for (int i = 0; i < m.maxLocals; i++) frame.setLocal(i, BasicValue.UNINITIALIZED_VALUE);
            Map<Integer, String> wide = widened.getOrDefault(f, Map.of());
            int slot = 0;
            for (int k = 0; f.local != null && k < f.local.size(); k++) {
                Object t = f.local.get(k);
                frame.setLocal(slot, value(t, wide.get(k)));
                slot += t == Opcodes.LONG || t == Opcodes.DOUBLE ? 2 : 1;
            }
            for (int k = 0; f.stack != null && k < f.stack.size(); k++) frame.push(value(f.stack.get(k), wide.get(-1 - k)));
            return frame;
        }

        private static BasicValue value(Object t, String was) {
            if (was != null) return new Ref(Type.getObjectType(OBJECT), was);
            if (t == Opcodes.INTEGER) return BasicValue.INT_VALUE;
            if (t == Opcodes.FLOAT) return BasicValue.FLOAT_VALUE;
            if (t == Opcodes.LONG) return BasicValue.LONG_VALUE;
            if (t == Opcodes.DOUBLE) return BasicValue.DOUBLE_VALUE;
            if (t == Opcodes.NULL) return NULL;
            return t instanceof String s ? new Ref(Type.getObjectType(s), null) : BasicValue.UNINITIALIZED_VALUE;
        }

        /** The values at a branch (or in front of a handler: the locals only) against the frame of its target. */
        private void flow(Frame<BasicValue> now, FrameNode target, boolean stack) {
            if (now == null || target == null) return;
            int slot = 0;
            for (int k = 0; target.local != null && k < target.local.size(); k++) {
                Object t = target.local.get(k);
                if (t instanceof String s) flow(now.getLocal(slot), target, k, s);
                slot += t == Opcodes.LONG || t == Opcodes.DOUBLE ? 2 : 1;
            }
            for (int k = 0; stack && target.stack != null && k < target.stack.size(); k++) {
                if (target.stack.get(k) instanceof String s) flow(now.getStack(k), target, -1 - k, s);
            }
        }

        private void flow(BasicValue v, FrameNode target, int entry, String to) {
            Map<Integer, String> wide = widened.get(target);
            if (wide != null && wide.containsKey(entry) || castFor(v, to) == null) return;
            widened.computeIfAbsent(target, k -> new HashMap<>()).put(entry, to);
            again = true;
        }

        @Override
        public BasicValue newValue(Type type) {
            return type != null && type.getSort() >= Type.ARRAY ? new Ref(type, null) : super.newValue(type);
        }

        @Override
        public BasicValue newOperation(AbstractInsnNode in) throws AnalyzerException {
            return in.getOpcode() == Opcodes.ACONST_NULL ? NULL : super.newOperation(in);
        }

        @Override
        public BasicValue unaryOperation(AbstractInsnNode in, BasicValue v) throws AnalyzerException {
            if (in.getOpcode() == Opcodes.GETFIELD) operand(in, List.of(v), 0, ((FieldInsnNode) in).owner);
            else if (in.getOpcode() == Opcodes.PUTSTATIC) operand(in, List.of(v), 0, name(Type.getType(((FieldInsnNode) in).desc)));
            else if (in.getOpcode() == Opcodes.ATHROW) operand(in, List.of(v), 0, "java/lang/Throwable");
            return super.unaryOperation(in, v);
        }

        @Override
        public BasicValue binaryOperation(AbstractInsnNode in, BasicValue a, BasicValue b) throws AnalyzerException {
            if (in.getOpcode() == Opcodes.AALOAD) {
                Type t = a.getType();
                return t.getSort() == Type.ARRAY ? newValue(Type.getType(t.getDescriptor().substring(1))) : NULL;
            }
            if (in.getOpcode() == Opcodes.PUTFIELD) {
                FieldInsnNode f = (FieldInsnNode) in;
                operand(in, List.of(a, b), 0, f.owner);
                operand(in, List.of(a, b), 1, name(Type.getType(f.desc)));
            }
            return super.binaryOperation(in, a, b);
        }

        @Override
        public BasicValue naryOperation(AbstractInsnNode in, List<? extends BasicValue> values) throws AnalyzerException {
            if (in instanceof MethodInsnNode call) {
                int k = 0;
                if (call.getOpcode() != Opcodes.INVOKESTATIC) {
                    // a constructor's receiver is not initialised yet; super and private calls are made on this
                    if (call.getOpcode() != Opcodes.INVOKESPECIAL) operand(in, values, 0, call.owner);
                    k = 1;
                }
                for (Type t : Type.getArgumentTypes(call.desc)) operand(in, values, k++, name(t));
            } else if (in instanceof InvokeDynamicInsnNode indy) {
                int k = 0;
                for (Type t : Type.getArgumentTypes(indy.desc)) operand(in, values, k++, name(t));
            }
            return super.naryOperation(in, values);
        }

        @Override
        public void returnOperation(AbstractInsnNode in, BasicValue v, BasicValue expected) {
            if (in.getOpcode() == Opcodes.ARETURN) operand(in, List.of(v), 0, name(Type.getReturnType(m.desc)));
        }

        private static String name(Type t) {
            return t.getSort() == Type.OBJECT ? t.getInternalName() : null;
        }
    }
}
