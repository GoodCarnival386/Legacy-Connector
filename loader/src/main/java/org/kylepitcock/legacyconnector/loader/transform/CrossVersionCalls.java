package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Calls from one legacy version's mod into classes only another version's mods hold (a 1.12.2 add-on calling a 1.7.10 mod's API, a 1.7.10 mod
 * calling a 1.12.2 library). Each side's game types are its own shim's ({@code legacyconnector/v1_12_2/net/minecraft/item/ItemStack} against
 * {@code legacyconnector/v1_7_10/...}), so the member the caller names does not exist with that descriptor. Three rewrites, all keeping the
 * class's stack map frames valid (classes are written without recomputing them):
 * <ul>
 * <li>a method or field reference whose descriptor holds the caller's game types becomes {@code invokedynamic} linked by
 *     {@code core.crossversion.CrossCalls} (by name, arity and convertible types; arguments and the result converted through the modern object).
 *     Class files before Java 7 cannot hold {@code invokedynamic}: there the call goes to a generated static method of the class that hands the
 *     boxed arguments to {@code CrossCalls.invoke}. A constructor call drops its {@code NEW}/{@code DUP} and becomes a factory call of the same kind;</li>
 * <li>a class that extends or implements another version's class gets a bridge for each of its methods whose signature holds its own game types,
 *     taking the other version's types, so the parent's calls reach the override;</li>
 * <li>a constructor's call of such a parent's constructor converts its arguments in place.</li>
 * </ul>
 * Calls whose descriptors hold no game types link as they are and are not touched.
 */
public final class CrossVersionCalls {
    static final String CALLS = "org/kylepitcock/legacyconnector/core/crossversion/CrossCalls";
    static final String CONVERT_OWNER = "org/kylepitcock/legacyconnector/core/crossversion/CrossVersion";
    static final String CONVERT_DESC = "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;";
    private static final Handle BOOTSTRAP = new Handle(Opcodes.H_INVOKESTATIC, CALLS, "link",
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/invoke/CallSite;", false);
    private static final String INVOKE_DESC = "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;";
    static final int STATIC = 0, VIRTUAL = 1, INTERFACE = 2, SPECIAL = 3, NEW = 4, GET_FIELD = 5, PUT_FIELD = 6, GET_STATIC = 7, PUT_STATIC = 8;

    /** Game types of the 1.7.10, 1.12.2 and Beta shims that sit at different paths in another shim. */
    private static final Map<String, String> TO_BETA = Map.of(
            "net/minecraft/nbt/NBTTagCompound", "net/minecraft/nbt/NbtCompound",
            "net/minecraft/tileentity/TileEntity", "net/minecraft/block/entity/BlockEntity",
            "net/minecraft/entity/player/EntityPlayer", "net/minecraft/entity/player/PlayerEntity");
    /** The same for a 1.20.1 mod (translated in place, its types are the modern ones). */
    private static final Map<String, String> TO_MODERN = Map.of(
            "net/minecraft/item/ItemStack", "net/minecraft/world/item/ItemStack",
            "net/minecraft/item/Item", "net/minecraft/world/item/Item",
            "net/minecraft/block/Block", "net/minecraft/world/level/block/Block",
            "net/minecraft/world/World", "net/minecraft/world/level/Level",
            "net/minecraft/entity/Entity", "net/minecraft/world/entity/Entity",
            "net/minecraft/entity/player/EntityPlayer", "net/minecraft/world/entity/player/Player",
            "net/minecraft/nbt/NBTTagCompound", "net/minecraft/nbt/CompoundTag",
            "net/minecraft/tileentity/TileEntity", "net/minecraft/world/level/block/entity/BlockEntity",
            "net/minecraftforge/fluids/FluidStack", "net/neoforged/neoforge/fluids/FluidStack");

    /** What one class's rewrite did. */
    public record Result(int calls, int bridges, int superConstructors, int skipped) {
        public boolean changed() {
            return calls + bridges + superConstructors > 0;
        }
    }

    private final ClassNode node;
    private final LegacyVersion version;
    private final Map<String, LegacyVersion> owners;
    private final Hierarchy hierarchy;
    private final ShimIndex shim;
    private final String[] own;
    private final Map<String, LegacyVersion> ancestorFamilies = new HashMap<>();
    private final List<MethodNode> helpers = new ArrayList<>();
    private int calls, bridges, superConstructors, skipped;

    private CrossVersionCalls(ClassNode node, LegacyVersion version, Map<String, LegacyVersion> owners, Hierarchy hierarchy, ShimIndex shim) {
        this.node = node;
        this.version = version;
        this.owners = owners;
        this.hierarchy = hierarchy;
        this.shim = shim;
        this.own = new String[] {"L" + version.linkPrefix(), "L" + version.shimPrefix(), "L" + version.synthPrefix()};
    }

    /**
     * @param owners class to the family whose jars alone hold it ({@link CrossVersionFit.Result#owners})
     */
    public static Result apply(ClassNode node, LegacyVersion version, Map<String, LegacyVersion> owners, Hierarchy hierarchy, ShimIndex shim) {
        if (owners.isEmpty() || version == LegacyVersion.V1_20_1) return new Result(0, 0, 0, 0);
        CrossVersionCalls c = new CrossVersionCalls(node, version, owners, hierarchy, shim);
        c.run();
        return new Result(c.calls, c.bridges, c.superConstructors, c.skipped);
    }

    private int classVersion() {
        return node.version & 0xFFFF;
    }

    private boolean isInterface() {
        return (node.access & Opcodes.ACC_INTERFACE) != 0;
    }

    private void run() {
        List<MethodNode> original = new ArrayList<>(node.methods);
        for (MethodNode m : original) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof MethodInsnNode mi) rewriteMethod(m, mi);
                else if (insn instanceof FieldInsnNode fi) rewriteField(m, fi);
            }
        }
        addBridges(original);
        node.methods.addAll(helpers);
    }

    // ---- who owns a class ----

    /** The family of a class only another family's jars hold (relocated copies included), or null for this family's and everything else. */
    private LegacyVersion foreignFamily(String owner) {
        if (owner == null) return null;
        if (owner.startsWith("[")) {
            Type t = Type.getType(owner).getElementType();
            if (t.getSort() != Type.OBJECT) return null;
            owner = t.getInternalName();
        }
        if (owner.startsWith("legacyconnector_relocated/v")) {
            for (LegacyVersion v : LegacyVersion.values()) {
                if (owner.startsWith(CrossVersionPackages.prefix(v))) return v.family() == version.family() ? null : v.family();
            }
            return null;
        }
        if (hierarchy.isLocal(owner) || hierarchy.isPeer(owner)) return null;
        LegacyVersion f = owners.get(owner);
        return f == null || f == version.family() ? null : f;
    }

    /** The family of the nearest ancestor of a class of this jar that another family's jars hold, or null. */
    private LegacyVersion ancestorFamily(String cls) {
        if (ancestorFamilies.containsKey(cls)) return ancestorFamilies.get(cls);
        ancestorFamilies.put(cls, null); // cycles
        LegacyVersion found = foreignFamily(cls);
        if (found == null) {
            ClassInfo info = hierarchy.find(cls);
            if (info != null && (hierarchy.isLocal(cls) || hierarchy.isPeer(cls))) {
                List<String> parents = new ArrayList<>();
                if (info.superName != null) parents.add(info.superName);
                parents.addAll(info.interfaces);
                for (String p : parents) {
                    found = ancestorFamily(p);
                    if (found != null) break;
                }
            }
        }
        ancestorFamilies.put(cls, found);
        return found;
    }

    private boolean ownTypes(String desc) {
        for (String p : own) if (desc.contains(p)) return true;
        return false;
    }

    // ---- call sites ----

    private void rewriteMethod(MethodNode m, MethodInsnNode mi) {
        LegacyVersion fam = foreignFamily(mi.owner);
        if (fam == null && !mi.name.equals("<init>") && (hierarchy.isLocal(mi.owner) || hierarchy.isPeer(mi.owner))
                && hierarchy.resolveMethod(mi.owner, mi.name, mi.desc) == Hierarchy.Lookup.UNKNOWN) {
            fam = ancestorFamily(mi.owner); // inherited from another version's class
        }
        if (fam == null || !ownTypes(mi.desc)) return;
        Type[] args = Type.getArgumentTypes(mi.desc);
        String ret = Type.getReturnType(mi.desc).getDescriptor();
        String params = argDescs(args);
        switch (mi.getOpcode()) {
            case Opcodes.INVOKESTATIC -> replace(m, mi, mi.owner, mi.name, STATIC, mi.desc);
            case Opcodes.INVOKEVIRTUAL -> replace(m, mi, mi.owner, mi.name, VIRTUAL, "(L" + mi.owner + ";" + params + ")" + ret);
            case Opcodes.INVOKEINTERFACE -> replace(m, mi, mi.owner, mi.name, INTERFACE, "(L" + mi.owner + ";" + params + ")" + ret);
            case Opcodes.INVOKESPECIAL -> {
                if (!mi.name.equals("<init>")) {
                    replace(m, mi, mi.owner, mi.name, SPECIAL, "(L" + node.name + ";" + params + ")" + ret);
                    return;
                }
                AbstractInsnNode created = matchingNew(m, mi);
                if (created != null) {
                    AbstractInsnNode dup = next(created);
                    if (replace(m, mi, mi.owner, "<init>", NEW, "(" + params + ")L" + mi.owner + ";")) {
                        m.instructions.remove(created);
                        m.instructions.remove(dup);
                    }
                } else if (m.name.equals("<init>") && mi.owner.equals(node.superName)) {
                    convertSuperConstructor(m, mi, fam);
                } else {
                    skipped++;
                }
            }
            default -> skipped++;
        }
    }

    private void rewriteField(MethodNode m, FieldInsnNode fi) {
        LegacyVersion fam = foreignFamily(fi.owner);
        if (fam == null && (hierarchy.isLocal(fi.owner) || hierarchy.isPeer(fi.owner))
                && hierarchy.resolveField(fi.owner, fi.name, fi.desc) == Hierarchy.Lookup.UNKNOWN) {
            fam = ancestorFamily(fi.owner);
        }
        if (fam == null || !ownTypes(fi.desc)) return;
        switch (fi.getOpcode()) {
            case Opcodes.GETFIELD -> replace(m, fi, fi.owner, fi.name, GET_FIELD, "(L" + fi.owner + ";)" + fi.desc);
            case Opcodes.PUTFIELD -> replace(m, fi, fi.owner, fi.name, PUT_FIELD, "(L" + fi.owner + ";" + fi.desc + ")V");
            case Opcodes.GETSTATIC -> replace(m, fi, fi.owner, fi.name, GET_STATIC, "()" + fi.desc);
            case Opcodes.PUTSTATIC -> replace(m, fi, fi.owner, fi.name, PUT_STATIC, "(" + fi.desc + ")V");
            default -> skipped++;
        }
    }

    /**
     * Puts a linked call of the same stack effect in place of {@code insn}: {@code invokedynamic} from Java 7 class files on, else a call of a
     * generated helper. False (and nothing changed) when the class file is too old for either.
     */
    private boolean replace(MethodNode m, AbstractInsnNode insn, String owner, String member, int kind, String siteDesc) {
        if (classVersion() >= Opcodes.V1_7) {
            m.instructions.set(insn, new InvokeDynamicInsnNode("cross", siteDesc, BOOTSTRAP, owner, member, kind));
            calls++;
            return true;
        }
        // class constants (LDC of a class) need Java 5 class files; an interface before Java 8 cannot hold the helper
        if (classVersion() < Opcodes.V1_5 || isInterface()) {
            skipped++;
            return false;
        }
        String helper = "mcc$cross$" + helpers.size();
        helpers.add(helper(helper, siteDesc, owner, member, kind));
        m.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, node.name, helper, siteDesc, false));
        calls++;
        return true;
    }

    /** {@code static R helper(args)}: boxes the arguments and returns {@code CrossCalls.invoke(...)}, unboxed. Straight-line: needs no frames. */
    private MethodNode helper(String name, String siteDesc, String owner, String member, int kind) {
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name, siteDesc, null, null);
        InsnList code = h.instructions;
        Type[] args = Type.getArgumentTypes(siteDesc);
        Type ret = Type.getReturnType(siteDesc);
        code.add(new LdcInsnNode(Type.getObjectType(node.name)));
        code.add(new LdcInsnNode(owner));
        code.add(new LdcInsnNode(member));
        code.add(pushInt(kind));
        code.add(new LdcInsnNode(siteDesc));
        code.add(pushInt(args.length));
        code.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
        int slot = 0;
        for (int i = 0; i < args.length; i++) {
            code.add(new InsnNode(Opcodes.DUP));
            code.add(pushInt(i));
            code.add(new VarInsnNode(args[i].getOpcode(Opcodes.ILOAD), slot));
            box(code, args[i]);
            code.add(new InsnNode(Opcodes.AASTORE));
            slot += args[i].getSize();
        }
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CALLS, "invoke", INVOKE_DESC, false));
        if (ret.getSort() == Type.VOID) {
            code.add(new InsnNode(Opcodes.POP));
            code.add(new InsnNode(Opcodes.RETURN));
        } else {
            unbox(code, ret);
            code.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        }
        h.maxLocals = slot;
        h.maxStack = 10; // class, owner, member, kind, desc, array, dup, index, value (two slots for a long/double)
        return h;
    }

    private static AbstractInsnNode pushInt(int v) {
        if (v >= -1 && v <= 5) return new InsnNode(Opcodes.ICONST_0 + v);
        if (v >= Byte.MIN_VALUE && v <= Byte.MAX_VALUE) return new IntInsnNode(Opcodes.BIPUSH, v);
        if (v >= Short.MIN_VALUE && v <= Short.MAX_VALUE) return new IntInsnNode(Opcodes.SIPUSH, v);
        return new LdcInsnNode(v);
    }

    private static void box(InsnList code, Type t) {
        String box = boxClass(t);
        if (box == null) return;
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, box, "valueOf", "(" + t.getDescriptor() + ")L" + box + ";", false));
    }

    private static void unbox(InsnList code, Type t) {
        String box = boxClass(t);
        if (box == null) {
            code.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getSort() == Type.ARRAY ? t.getDescriptor() : t.getInternalName()));
            return;
        }
        code.add(new TypeInsnNode(Opcodes.CHECKCAST, box));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box, t.getClassName() + "Value", "()" + t.getDescriptor(), false));
    }

    private static String boxClass(Type t) {
        return switch (t.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.BYTE -> "java/lang/Byte";
            case Type.CHAR -> "java/lang/Character";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
    }

    private static String argDescs(Type[] args) {
        StringBuilder sb = new StringBuilder();
        for (Type t : args) sb.append(t.getDescriptor());
        return sb.toString();
    }

    private static AbstractInsnNode next(AbstractInsnNode insn) {
        AbstractInsnNode n = insn.getNext();
        while (n != null && n.getOpcode() < 0) n = n.getNext();
        return n;
    }

    /**
     * The {@code NEW} whose object the constructor call initializes, when it is followed straight by {@code DUP} and no stack map frame lies
     * between it and the call (a frame there would name the removed {@code NEW}); null otherwise.
     */
    private static AbstractInsnNode matchingNew(MethodNode m, MethodInsnNode init) {
        int pending = 0;
        boolean frame = false;
        for (AbstractInsnNode p = init.getPrevious(); p != null; p = p.getPrevious()) {
            if (p instanceof FrameNode) frame = true;
            if (p instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL && c.name.equals("<init>") && c.owner.equals(init.owner)) pending++;
            if (p instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(init.owner)) {
                if (pending > 0) {
                    pending--;
                    continue;
                }
                AbstractInsnNode dup = next(t);
                return !frame && dup != null && dup.getOpcode() == Opcodes.DUP ? t : null;
            }
        }
        return null;
    }

    // ---- super constructors and bridges ----

    /** {@code super(...)} into another version's class: each argument of this version's game types is converted to that version's, in place. */
    private void convertSuperConstructor(MethodNode m, MethodInsnNode mi, LegacyVersion fam) {
        String mapped = mapDesc(mi.desc, fam);
        if (mapped == null || classVersion() < Opcodes.V1_5) {
            skipped++;
            return;
        }
        Type[] from = Type.getArgumentTypes(mi.desc);
        Type[] to = Type.getArgumentTypes(mapped);
        int base = m.maxLocals;
        int[] slots = new int[from.length];
        int size = 0;
        for (int i = 0; i < from.length; i++) {
            slots[i] = base + size;
            size += from[i].getSize();
        }
        InsnList code = new InsnList();
        for (int i = from.length - 1; i >= 0; i--) code.add(new VarInsnNode(from[i].getOpcode(Opcodes.ISTORE), slots[i]));
        for (int i = 0; i < from.length; i++) {
            code.add(new VarInsnNode(from[i].getOpcode(Opcodes.ILOAD), slots[i]));
            if (!from[i].equals(to[i])) convert(code, to[i]);
        }
        m.instructions.insertBefore(mi, code);
        mi.desc = mapped;
        m.maxLocals = base + size;
        m.maxStack += 2;
        superConstructors++;
    }

    /** Converts the value on the stack to {@code target} ({@code CrossVersion.convert}, then a cast). */
    private static void convert(InsnList code, Type target) {
        code.add(new LdcInsnNode(target));
        code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CONVERT_OWNER, "convert", CONVERT_DESC, false));
        code.add(new TypeInsnNode(Opcodes.CHECKCAST, target.getSort() == Type.ARRAY ? target.getDescriptor() : target.getInternalName()));
    }

    /** For a class extending or implementing another version's class: bridges taking that version's game types to its overrides. */
    private void addBridges(List<MethodNode> original) {
        if (isInterface() || classVersion() < Opcodes.V1_5) return;
        LegacyVersion fam = null;
        if (node.superName != null) fam = ancestorFamily(node.superName);
        for (int i = 0; fam == null && i < node.interfaces.size(); i++) fam = ancestorFamily(node.interfaces.get(i));
        if (fam == null) return;
        Set<String> declared = new HashSet<>();
        for (MethodNode m : node.methods) declared.add(m.name + m.desc);
        for (MethodNode m : original) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_BRIDGE)) != 0) continue;
            if ((m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue; // package-private: another package's parent cannot call it
            if (m.name.startsWith("<") || !ownTypes(m.desc)) continue;
            String mapped = mapDesc(m.desc, fam);
            if (mapped == null || mapped.equals(m.desc) || !declared.add(m.name + mapped)) continue;
            node.methods.add(bridge(m, mapped));
            bridges++;
        }
    }

    private MethodNode bridge(MethodNode target, String desc) {
        int access = (target.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE;
        MethodNode b = new MethodNode(access, target.name, desc, null, target.exceptions == null ? null : target.exceptions.toArray(new String[0]));
        InsnList code = b.instructions;
        Type[] from = Type.getArgumentTypes(desc);
        Type[] to = Type.getArgumentTypes(target.desc);
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (int i = 0; i < from.length; i++) {
            code.add(new VarInsnNode(from[i].getOpcode(Opcodes.ILOAD), slot));
            if (!from[i].equals(to[i])) convert(code, to[i]);
            slot += from[i].getSize();
        }
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, target.name, target.desc, false));
        Type ret = Type.getReturnType(desc);
        if (!ret.equals(Type.getReturnType(target.desc))) convert(code, ret);
        code.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        b.maxLocals = slot;
        b.maxStack = slot + 2;
        return b;
    }

    /** {@code desc} with this version's game types replaced by {@code fam}'s; null when one of them has no counterpart there. */
    private String mapDesc(String desc, LegacyVersion fam) {
        Type[] args = Type.getArgumentTypes(desc);
        StringBuilder sb = new StringBuilder("(");
        for (Type t : args) {
            Type m = mapType(t, fam);
            if (m == null) return null;
            sb.append(m.getDescriptor());
        }
        Type r = mapType(Type.getReturnType(desc), fam);
        if (r == null) return null;
        return sb.append(')').append(r.getDescriptor()).toString();
    }

    private Type mapType(Type t, LegacyVersion fam) {
        if (t.getSort() == Type.ARRAY) {
            Type e = mapType(t.getElementType(), fam);
            return e == null ? null : Type.getType("[".repeat(t.getDimensions()) + e.getDescriptor());
        }
        if (t.getSort() != Type.OBJECT || !ownTypes(t.getDescriptor())) return t;
        String c = counterpart(t.getInternalName(), fam);
        return c == null ? null : Type.getObjectType(c);
    }

    /** The class at the same place in {@code fam}'s shim (or its modern equivalent for 1.20.1), or null. */
    private String counterpart(String internal, LegacyVersion fam) {
        String rel = null;
        for (String p : new String[] {version.linkPrefix(), version.shimPrefix()}) {
            if (internal.startsWith(p)) {
                rel = internal.substring(p.length());
                break;
            }
        }
        if (rel == null) return null;
        if (fam == LegacyVersion.V1_20_1) return TO_MODERN.get(rel);
        String prefix = fam.linkPrefix();
        if (shim.contains(prefix + rel)) return prefix + rel;
        String alias = null;
        if (fam == LegacyVersion.VB1_7_3) alias = TO_BETA.get(rel);
        else if (version.family() == LegacyVersion.VB1_7_3) {
            for (var e : TO_BETA.entrySet()) if (e.getValue().equals(rel)) alias = e.getKey();
        }
        return alias != null && shim.contains(prefix + alias) ? prefix + alias : null;
    }
}
