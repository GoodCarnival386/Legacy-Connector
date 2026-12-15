package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage B: Minecraft 1.19 replaced {@code java.util.Random} with {@code RandomSource} in about 750 signatures (block ticks, world generation,
 * models, {@code Mth}, the {@code random} fields of entities and levels). Instead of a table row per member, this pass works on the translated class
 * (names already the host's) and converts wherever the host declares the {@code RandomSource} form of a member the mod names with {@code Random}
 * ({@code mc-members.index.gz}):
 * <ul>
 *   <li>a call: each {@code Random} argument becomes a {@code RandomSource}, a {@code Random} result is converted back;</li>
 *   <li>a field ({@code entity.random}, {@code level.random}, {@code Mth.RANDOM}): read as the {@code RandomSource} it is, converted for the mod; a write
 *       converts the other way;</li>
 *   <li>an override ({@code animateTick(..., Random)} of a block, {@code getQuads(..., Random)} of a model): the class gets the host-shaped method,
 *       which converts and calls the mod's.</li>
 * </ul>
 * Conversions go through {@code Random1182} of the runtime, whose views unwrap instead of nesting. A member the mod (or a jar of its set) declares
 * itself keeps its signature.
 */
final class Random1182Pass {
    static final String RANDOM = "Ljava/util/Random;";
    static final String SOURCE = "Lnet/minecraft/util/RandomSource;";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_18_2/migrate/Random1182";
    // Object: a value 1.18.2 typed as a Random may be a Minecraft class that is a RandomSource on 1.21.1 (WorldgenRandom extended Random in 1.18.2)
    private static final String TO_SOURCE = "(Ljava/lang/Object;)" + SOURCE;
    private static final String TO_RANDOM = "(" + SOURCE + ")" + RANDOM;

    private Random1182Pass() {}

    /** Converts one class; returns the number of calls, field accesses and bridges changed or added. */
    static int apply(ClassNode node, Mc1201Hierarchy h) {
        return apply(node, h, java.util.Set.of());
    }

    /**
     * {@code rewritten}: call keys ({@code owner.name+desc}, host names) that a stage's call table rewrites (a RandomSource method 1.21.1 changed
     * again, {@code ItemStack.hurt}): a call converted to that form reaches the row as if the host declared it.
     */
    static int apply(ClassNode node, Mc1201Hierarchy h, java.util.Set<String> rewritten) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn instanceof MethodInsnNode call && call.desc.contains(RANDOM)) {
                    if (convertCall(m, call, h, rewritten)) n++;
                } else if (insn instanceof FieldInsnNode f && f.desc.equals(RANDOM)) {
                    if (convertField(m, f, h)) n++;
                }
                insn = next;
            }
        }
        n += bridges(node, h);
        return n;
    }

    /** The host class on the way up from {@code owner} that declares {@code nameAndDesc} (a method {@code name+desc} or a field {@code name:desc}), or null. */
    private static String hostDeclaring(String owner, String nameAndDesc, boolean field, Mc1201Hierarchy h) {
        for (String a : h.minecraftAncestors(owner)) {
            McMembers1201.Members members = McMembers1201.get(a);
            if (members != null && (field ? members.fields() : members.methods()).contains(nameAndDesc)) return a;
        }
        return null;
    }

    private static boolean convertCall(MethodNode m, MethodInsnNode call, Mc1201Hierarchy h, java.util.Set<String> rewritten) {
        if (call.owner.startsWith("[") || call.owner.equals("java/util/Random")) return false;
        String newDesc = call.desc.replace(RANDOM, SOURCE);
        if (h.declaredIn(call.owner, call.name, call.desc) == Mc1201Hierarchy.Origin.MOD) return false;
        if (hostDeclaring(call.owner, call.name + newDesc, false, h) == null && !rewrittenOnTheWayUp(call.owner, call.name + newDesc, h, rewritten)) return false;
        Type[] args = Type.getArgumentTypes(call.desc);
        int randoms = 0;
        for (Type t : args) if (t.getDescriptor().equals(RANDOM)) randoms++;
        if (randoms == 1 && args[args.length - 1].getDescriptor().equals(RANDOM)) {
            // the usual case (Mth.nextInt(random, a, b) excepted): the Random is on top of the stack
            m.instructions.insertBefore(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "source", TO_SOURCE, false));
        } else if (randoms > 0) {
            // park the arguments in fresh locals, then push them back converted
            int[] slot = new int[args.length];
            int next = m.maxLocals;
            for (int i = 0; i < args.length; i++) {
                slot[i] = next;
                next += args[i].getSize();
            }
            InsnList il = new InsnList();
            for (int i = args.length - 1; i >= 0; i--) il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slot[i]));
            for (int i = 0; i < args.length; i++) {
                il.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slot[i]));
                if (args[i].getDescriptor().equals(RANDOM)) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "source", TO_SOURCE, false));
            }
            m.instructions.insertBefore(call, il);
            m.maxLocals = next;
        }
        if (Type.getReturnType(call.desc).getDescriptor().equals(RANDOM)) {
            m.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "random", TO_RANDOM, false));
        }
        call.desc = newDesc;
        m.maxStack += 2;
        return true;
    }

    private static boolean rewrittenOnTheWayUp(String owner, String nameAndDesc, Mc1201Hierarchy h, java.util.Set<String> rewritten) {
        if (rewritten.isEmpty()) return false;
        for (String a : h.minecraftAncestors(owner)) if (rewritten.contains(a + "." + nameAndDesc)) return true;
        return false;
    }

    private static boolean convertField(MethodNode m, FieldInsnNode f, Mc1201Hierarchy h) {
        if (h.declaredByModOrPeer(f.owner, f.name, f.desc)) return false;
        if (hostDeclaring(f.owner, f.name + ":" + SOURCE, true, h) == null) return false;
        int op = f.getOpcode();
        if (op == Opcodes.GETFIELD || op == Opcodes.GETSTATIC) {
            m.instructions.insert(f, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "random", TO_RANDOM, false));
        } else {
            m.instructions.insertBefore(f, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "source", TO_SOURCE, false));
        }
        f.desc = SOURCE;
        m.maxStack += 1;
        return true;
    }

    /** Host-shaped methods for the mod's overrides that still take (or answer) {@code Random}. */
    private static int bridges(ClassNode node, Mc1201Hierarchy h) {
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        List<MethodNode> added = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) != 0 || m.name.startsWith("<") || !m.desc.contains(RANDOM)) continue;
            String newDesc = m.desc.replace(RANDOM, SOURCE);
            if (declares(node, m.name, newDesc) || declares(added, m.name, newDesc)) continue;
            if (hostDeclaring(node.name, m.name + newDesc, false, h) == null) continue;
            int access = (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_SYNTHETIC;
            if (access == Opcodes.ACC_SYNTHETIC) access |= Opcodes.ACC_PUBLIC;
            MethodNode b = new MethodNode(access, m.name, newDesc, null, m.exceptions == null ? null : m.exceptions.toArray(new String[0]));
            InsnList il = b.instructions;
            il.add(new VarInsnNode(Opcodes.ALOAD, 0));
            int slot = 1;
            for (Type t : Type.getArgumentTypes(newDesc)) {
                il.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
                if (t.getDescriptor().equals(SOURCE)) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "random", TO_RANDOM, false));
                slot += t.getSize();
            }
            il.add(new MethodInsnNode(itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, node.name, m.name, m.desc, itf));
            Type ret = Type.getReturnType(m.desc);
            if (ret.getDescriptor().equals(RANDOM)) il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "source", TO_SOURCE, false));
            il.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            b.maxLocals = slot;
            b.maxStack = slot + 2;
            added.add(b);
        }
        node.methods.addAll(added);
        return added.size();
    }

    private static boolean declares(ClassNode node, String name, String desc) {
        return declares(node.methods, name, desc);
    }

    private static boolean declares(List<MethodNode> methods, String name, String desc) {
        for (MethodNode m : methods) if (m.name.equals(name) && m.desc.equals(desc)) return true;
        return false;
    }
}
