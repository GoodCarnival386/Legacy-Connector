package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage C: a 1.18.2 / 1.19.2 resource pack class declares {@code getResource(type, id)} as an opened stream, {@code getResources(type,
 * namespace, path, [maxDepth,] filter)} and {@code getRootResource(name)}; 1.19.3 replaced them with a supplier-returning {@code getResource},
 * {@code listResources(type, namespace, path, output)} and {@code getRootResource(path...)}, so the pack missed the methods 1.21.1 calls. A class
 * declaring the old forms gets {@code LegacyPack1192} (delegates to its own old methods) and the new methods, answered by
 * {@code PackResources1192} from the delegates. Runs after the call migration, so the delegates call the mod's own methods.
 */
final class PackResources1192Pass {
    private static final String PT = "Lnet/minecraft/server/packs/PackType;";
    private static final String RL = "Lnet/minecraft/resources/ResourceLocation;";
    private static final String IN = "Ljava/io/InputStream;";
    private static final String SUP = "Lnet/minecraft/server/packs/resources/IoSupplier;";
    static final String OLD_GET = "(" + PT + RL + ")" + IN;
    static final String OLD_HAS = "(" + PT + RL + ")Z";
    static final String OLD_LIST_1182 = "(" + PT + "Ljava/lang/String;Ljava/lang/String;ILjava/util/function/Predicate;)Ljava/util/Collection;";
    static final String OLD_LIST_1192 = "(" + PT + "Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Collection;";
    static final String OLD_ROOT = "(Ljava/lang/String;)" + IN;
    static final String IFACE = "org/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyPack1192";
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_19_2/migrate/PackResources1192";

    private PackResources1192Pass() {}

    static int apply(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        boolean get = declares(node, "getResource", OLD_GET), has = declares(node, "hasResource", OLD_HAS), root = declares(node, "getRootResource", OLD_ROOT);
        String list = declares(node, "getResources", OLD_LIST_1182) ? OLD_LIST_1182 : declares(node, "getResources", OLD_LIST_1192) ? OLD_LIST_1192 : null;
        if (!get && list == null) return 0;
        int n = 0;
        if (!node.interfaces.contains(IFACE)) node.interfaces.add(IFACE);
        if (get) {
            n += delegate(node, "legacyconnector$open", "(" + PT + RL + ")" + IN, "getResource", OLD_GET, null);
            if (!declares(node, "getResource", "(" + PT + RL + ")" + SUP))
                n += bridge(node, "getResource", "(" + PT + RL + ")" + SUP, "resource", "(Ljava/lang/Object;" + PT + RL + ")" + SUP);
        }
        // hasResource was abstract in the old PackResources: the class or a subclass declares it
        if (get || has) n += delegate(node, "legacyconnector$has", OLD_HAS, "hasResource", OLD_HAS, null);
        if (list != null) {
            n += delegate(node, "legacyconnector$list", "(" + PT + "Ljava/lang/String;Ljava/lang/String;)Ljava/util/Collection;", "getResources", list, list);
            String desc = "(" + PT + "Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/server/packs/PackResources$ResourceOutput;)V";
            if (!declares(node, "listResources", desc))
                n += bridge(node, "listResources", desc, "listResources", "(Ljava/lang/Object;" + desc.substring(1));
        }
        if (root) {
            n += delegate(node, "legacyconnector$root", OLD_ROOT, "getRootResource", OLD_ROOT, null);
            if (!declares(node, "getRootResource", "([Ljava/lang/String;)" + SUP))
                n += bridge(node, "getRootResource", "([Ljava/lang/String;)" + SUP, "root", "(Ljava/lang/Object;[Ljava/lang/String;)" + SUP);
        }
        return n;
    }

    private static boolean declares(ClassNode node, String name, String desc) {
        for (MethodNode m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true;
        return false;
    }

    /** {@code name(desc)} calling the class's own {@code target(targetDesc)}; a list delegate adds no depth limit and a filter taking every name. */
    private static int delegate(ClassNode node, String name, String desc, String target, String targetDesc, String list) {
        if (declares(node, name, desc)) return 0;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, name, desc, null, new String[] {"java/io/IOException"});
        if (target.equals("hasResource") || target.equals("getResources")) m.exceptions.clear();
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        if (list != null) {
            if (list.equals(OLD_LIST_1182)) m.instructions.add(new LdcInsnNode(Integer.MAX_VALUE));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "any", "()Ljava/util/function/Predicate;", false));
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, target, targetDesc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxLocals = slot;
        m.maxStack = slot + 2;
        node.methods.add(m);
        return 1;
    }

    /** 1.21.1's {@code name(desc)} answered by the static {@code helper(Object, args...)}. */
    private static int bridge(ClassNode node, String name, String desc, String helper, String helperDesc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, name, desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, helper, helperDesc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxLocals = slot;
        m.maxStack = slot;
        node.methods.add(m);
        return 1;
    }
}
