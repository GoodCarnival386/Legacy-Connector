package org.kylebeep.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The entries of a class transformer's lookup table that a mod chooses while it is constructed (Immibis Core: which power system the energy trait is).
 * The layer translates every class before that, so the choosing method ({@code static void}, no arguments) is read through: {@code Loader.isModLoaded}
 * answers as FML would, and a configuration getter (a static call with a name and a default, returning the text) answers with its default, as in a
 * fresh installation. Nothing of the mod runs; at anything the answer depends on that is not known here, the method is left out.
 */
final class ChosenPuts {
    private static final Object UNKNOWN = new Object();
    private static final int MAX_STEPS = 10_000;

    private record Table(String owner, String name) {}

    private ChosenPuts() {}

    /**
     * @param fields the maps a transformer reads, as {@code owner/Name:field}
     * @param modIds the ids FML's loader would have listed
     * @return owner, field, key class, value class for every put on the way the method would have taken
     */
    static List<String[]> of(Path jar, Set<String> fields, Set<String> modIds) {
        List<String[]> puts = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var e = entries.nextElement();
                if (!e.getName().endsWith(".class") || e.getSize() > 400_000) continue;
                ClassNode node = new ClassNode();
                try (InputStream in = zip.getInputStream(e)) {
                    new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
                for (MethodNode m : node.methods) {
                    if ((m.access & Opcodes.ACC_STATIC) == 0 || !m.desc.equals("()V") || m.name.equals("<clinit>") || !putsInto(m, fields)) continue;
                    List<String[]> made = walk(m, fields, modIds);
                    if (made != null) puts.addAll(made);
                }
            }
        } catch (IOException | RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger("Legacy Connector").debug("Legacy Connector: {} could not be scanned for chosen registrations: {}", jar.getFileName(), ex.toString());
        }
        return puts;
    }

    private static boolean putsInto(MethodNode m, Set<String> fields) {
        for (AbstractInsnNode insn : m.instructions) {
            if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && fields.contains(f.owner + ":" + f.name)) return true;
        }
        return false;
    }

    /** The puts made on the way to the method's return, or null when the way depends on something unknown. */
    private static List<String[]> walk(MethodNode m, Set<String> fields, Set<String> modIds) {
        List<String[]> puts = new ArrayList<>();
        List<Object> stack = new ArrayList<>();
        Map<Integer, Object> locals = new HashMap<>();
        AbstractInsnNode insn = m.instructions.getFirst();
        for (int step = 0; insn != null && step < MAX_STEPS; step++) {
            AbstractInsnNode next = insn.getNext();
            int op = insn.getOpcode();
            if (op < 0 || op == Opcodes.NOP || op == Opcodes.CHECKCAST) {
                // a label, a line, or the value stays
            } else if (op == Opcodes.RETURN) {
                return puts;
            } else if (op == Opcodes.GOTO) {
                next = ((JumpInsnNode) insn).label;
            } else if (insn instanceof LdcInsnNode ldc) {
                stack.add(ldc.cst instanceof String || ldc.cst instanceof Type ? ldc.cst : UNKNOWN);
            } else if (insn instanceof FieldInsnNode f && op == Opcodes.GETSTATIC) {
                stack.add(fields.contains(f.owner + ":" + f.name) ? new Table(f.owner, f.name) : UNKNOWN);
            } else if (op == Opcodes.NEW || op == Opcodes.ACONST_NULL || op >= Opcodes.ICONST_M1 && op <= Opcodes.SIPUSH) {
                stack.add(UNKNOWN);
            } else if (op == Opcodes.DUP && !stack.isEmpty()) {
                stack.add(stack.get(stack.size() - 1));
            } else if (op == Opcodes.POP && !stack.isEmpty()) {
                stack.remove(stack.size() - 1);
            } else if (op == Opcodes.ASTORE && !stack.isEmpty()) {
                locals.put(((VarInsnNode) insn).var, stack.remove(stack.size() - 1));
            } else if (op == Opcodes.ALOAD) {
                stack.add(locals.getOrDefault(((VarInsnNode) insn).var, UNKNOWN));
            } else if ((op == Opcodes.IFEQ || op == Opcodes.IFNE) && !stack.isEmpty()) {
                if (!(stack.remove(stack.size() - 1) instanceof Boolean known)) return null;
                if (known == (op == Opcodes.IFNE)) next = ((JumpInsnNode) insn).label;
            } else if (insn instanceof InvokeDynamicInsnNode dynamic) {
                for (int i = Type.getArgumentTypes(dynamic.desc).length; i > 0 && !stack.isEmpty(); i--) stack.remove(stack.size() - 1);
                stack.add(UNKNOWN);
            } else if (insn instanceof MethodInsnNode call) {
                if (!call(call, stack, modIds, puts)) return null;
            } else {
                return null;
            }
            insn = next;
        }
        return null;
    }

    private static boolean call(MethodInsnNode mi, List<Object> stack, Set<String> modIds, List<String[]> puts) {
        Type[] types = Type.getArgumentTypes(mi.desc);
        boolean isStatic = mi.getOpcode() == Opcodes.INVOKESTATIC;
        if (stack.size() < types.length + (isStatic ? 0 : 1)) return false;
        Object[] args = new Object[types.length];
        for (int i = types.length - 1; i >= 0; i--) args[i] = stack.remove(stack.size() - 1);
        Object self = isStatic ? null : stack.remove(stack.size() - 1);
        Object result = UNKNOWN;
        if (self == null && isStatic && mi.name.equals("isModLoaded") && mi.owner.endsWith("/fml/common/Loader") && args.length == 1 && args[0] instanceof String id) {
            result = modIds.contains(id);
        } else if (self instanceof String text && (mi.name.equals("equals") || mi.name.equals("equalsIgnoreCase")) && args.length == 1 && args[0] instanceof String other) {
            result = mi.name.equals("equals") ? text.equals(other) : text.equalsIgnoreCase(other);
        } else if (isStatic && args.length >= 2 && args[0] instanceof String && args[1] instanceof String && mi.name.startsWith("get")
                && Type.getReturnType(mi.desc).getDescriptor().equals("Ljava/lang/String;")) {
            result = args[1];
        } else if (self instanceof Table table && mi.name.equals("put") && args.length == 2 && args[0] instanceof Type key && args[1] instanceof Type value) {
            puts.add(new String[] {table.owner().replace('/', '.'), table.name(), key.getClassName(), value.getClassName()});
        }
        if (Type.getReturnType(mi.desc) != Type.VOID_TYPE) stack.add(result);
        return true;
    }
}
