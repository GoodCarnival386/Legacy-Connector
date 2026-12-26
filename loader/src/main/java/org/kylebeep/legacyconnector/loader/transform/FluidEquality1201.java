package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * Comparisons of fluid stacks in a mod's code. Forge's {@code FluidStack} had a value {@code equals} and {@code hashCode} (fluid and tag, not the amount),
 * NeoForge 1.21.1's compares by identity. In a class that names {@code FluidStack} the calls that compare or hash objects go to
 * {@code v1_20_1.migrate.FluidEquality}, which answers as Forge did for a fluid stack and as before for everything else: {@code equals}, {@code hashCode},
 * {@code Objects.equals/hashCode/hash}, the generated methods of a record with a fluid stack, and a map's calls with a fluid stack as key.
 * <p>
 * Not covered: a stack compared inside library code ({@code List.contains}, {@code Set<FluidStack>}, a collector's map, method references).
 */
final class FluidEquality1201 {
    static final String STACK = "net/neoforged/neoforge/fluids/FluidStack";
    static final String OWNER = "org/kylebeep/legacyconnector/v1_20_1/migrate/FluidEquality";
    private static final String OBJECT = "java/lang/Object";
    /** Map calls whose first argument is a key, with one to three arguments. */
    private static final Set<String> KEYED = Set.of("get", "containsKey", "getOrDefault", "put", "putIfAbsent", "computeIfAbsent", "computeIfPresent", "compute", "merge", "remove",
            "getInt", "getLong", "removeInt", "removeLong", "addTo");

    private FluidEquality1201() {}

    /** The number of calls changed. */
    static int apply(ClassNode node) {
        if (!mentions(node)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean keyed = false;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof InvokeDynamicInsnNode d && record(d)) n++;
                if (!(in instanceof MethodInsnNode c)) continue;
                keyed |= keyArguments(c) > 0;
                String to = compares(c);
                if (to == null) continue;
                c.desc = to.equals("equal") || to.equals("objectsEqual") ? "(Ljava/lang/Object;Ljava/lang/Object;)Z" : to.equals("hashAll") ? "([Ljava/lang/Object;)I"
                        : "(Ljava/lang/Object;)I";
                c.name = to;
                c.owner = OWNER;
                c.itf = false;
                c.setOpcode(Opcodes.INVOKESTATIC);
                n++;
            }
            if (keyed) n += keys(node, m);
        }
        return n;
    }

    private static String compares(MethodInsnNode c) {
        if (c.getOpcode() == Opcodes.INVOKEVIRTUAL && (c.owner.equals(STACK) || c.owner.equals(OBJECT))) {
            if (c.name.equals("equals") && c.desc.equals("(Ljava/lang/Object;)Z")) return "equal";
            if (c.name.equals("hashCode") && c.desc.equals("()I")) return "hash";
        }
        if (c.getOpcode() == Opcodes.INVOKESTATIC && c.owner.equals("java/util/Objects")) {
            if (c.name.equals("equals")) return "objectsEqual";
            if (c.name.equals("hashCode")) return "objectsHash";
            if (c.name.equals("hash")) return "hashAll";
        }
        return null;
    }

    private static boolean record(InvokeDynamicInsnNode d) {
        if (!d.bsm.getOwner().equals("java/lang/runtime/ObjectMethods") || !d.name.equals("equals") && !d.name.equals("hashCode")) return false;
        for (Object a : d.bsmArgs) {
            if (a instanceof Handle h && h.getDesc().equals("L" + STACK + ";")) {
                d.bsm = new Handle(Opcodes.H_INVOKESTATIC, OWNER, d.bsm.getName(), d.bsm.getDesc(), false);
                return true;
            }
        }
        return false;
    }

    /** How many arguments the call has when it is a map's call with an object as key, else 0. */
    private static int keyArguments(MethodInsnNode c) {
        if (c.getOpcode() != Opcodes.INVOKEINTERFACE && c.getOpcode() != Opcodes.INVOKEVIRTUAL || !KEYED.contains(c.name)) return 0;
        if (!c.owner.endsWith("Map") || !c.owner.startsWith("java/util/") && !c.owner.startsWith("it/unimi/dsi/fastutil/objects/Object2")) return 0;
        Type[] args = Type.getArgumentTypes(c.desc);
        return args.length > 0 && args[0].getDescriptor().equals("Ljava/lang/Object;") ? args.length : 0;
    }

    /** {@code map.get(stack)} becomes {@code map.get(FluidEquality.keyIn(map, stack))}. */
    private static int keys(ClassNode node, MethodNode m) {
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new Stacks()).analyze(node.name, m);
        } catch (AnalyzerException | RuntimeException e) {
            return 0; // code the analyzer cannot follow stays as it is
        }
        AbstractInsnNode[] insns = m.instructions.toArray();
        int n = 0;
        for (int i = 0; i < insns.length; i++) {
            if (!(insns[i] instanceof MethodInsnNode c) || frames[i] == null) continue;
            int args = keyArguments(c);
            if (args == 0 || !Stacks.STACK_VALUE.equals(frames[i].getStack(frames[i].getStackSize() - args))) continue;
            Type[] types = Type.getArgumentTypes(c.desc);
            InsnList before = new InsnList();
            int local = m.maxLocals;
            int[] at = new int[args];
            for (int a = 1; a < args; a++) {
                at[a] = local;
                local += types[a].getSize();
            }
            for (int a = args - 1; a > 0; a--) before.add(new VarInsnNode(types[a].getOpcode(Opcodes.ISTORE), at[a]));
            before.add(new InsnNode(Opcodes.SWAP));       // key, map
            before.add(new InsnNode(Opcodes.DUP_X1));     // map, key, map
            before.add(new InsnNode(Opcodes.SWAP));       // map, map, key
            before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER, "keyIn", "(Ljava/util/Map;Ljava/lang/Object;)Ljava/lang/Object;", false));
            for (int a = 1; a < args; a++) before.add(new VarInsnNode(types[a].getOpcode(Opcodes.ILOAD), at[a]));
            m.instructions.insertBefore(c, before);
            m.maxLocals = local;
            m.maxStack += 2;
            n++;
        }
        return n;
    }

    private static boolean mentions(ClassNode node) {
        for (FieldNode f : node.fields) if (f.desc.contains(STACK)) return true;
        for (MethodNode m : node.methods) {
            if (m.desc.contains(STACK)) return true;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && (c.owner.equals(STACK) || c.desc.contains(STACK)) || in instanceof FieldInsnNode f && f.desc.contains(STACK)
                        || in instanceof TypeInsnNode t && t.desc.equals(STACK)) return true;
            }
        }
        return false;
    }

    /** Tells fluid stacks from other objects. */
    private static final class Stacks extends BasicInterpreter {
        static final BasicValue STACK_VALUE = new BasicValue(Type.getObjectType(STACK));

        Stacks() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            return STACK_VALUE.getType().equals(type) ? STACK_VALUE : super.newValue(type);
        }
    }
}
