package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The static arrays 1.4.7 to 1.6.4 kept a block's numbers in, by block id ({@code Block.lightOpacity}, {@code lightValue}, {@code opaqueCubeLookup},
 * {@code canBlockGrass}, {@code useNeighborBrightness}). Here a block holds them itself. {@link ShimLinker} made each read of such a field a call of the
 * facade's {@code mcc$get$<name>()}; this pass, right after it:
 * <ul>
 * <li>asks {@code mcc$table$<name>(version)} instead, so that the runtime need not look through the stack for the mod's version;</li>
 * <li>makes the array stores of that method calls of the facade's {@code mcc$store}, which stores (any array) and tells the block when the array is one of
 * these. A constructor of a block hands over the block too: it writes at the id it was given, and the block may have got another.</li>
 * </ul>
 * {@code Block.blocksList} and {@code Item.itemsList} get the first half only: mods read them once per id, up to 32000 times in a row.
 * Which fields these are is the facade's business: those it has a {@code mcc$table$} method for.
 */
final class NumberTables {
    static final String TABLE_PREFIX = "mcc$table$";
    static final String STORE = "mcc$store";
    private static final String STORE_DESC = "(Ljava/lang/Object;II)V";

    private NumberTables() {}

    static int apply(ClassNode node, Hierarchy h) {
        if (h.version() == null || h.version().forward() == null) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            String facade = null;
            for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
                if (!(i instanceof MethodInsnNode c) || c.getOpcode() != Opcodes.INVOKESTATIC || !c.name.startsWith("mcc$get$")
                        || !c.desc.startsWith("()[")) continue;
                String table = TABLE_PREFIX + c.name.substring("mcc$get$".length()), desc = "(Ljava/lang/String;)" + c.desc.substring(2);
                var host = h.find(c.owner);
                if (host == null || !h.isShim(c.owner) || !host.hasMethod(table, desc)) continue;
                m.instructions.insertBefore(c, new LdcInsnNode(h.version().id()));
                c.name = table;
                c.desc = desc;
                if (c.desc.endsWith("[I") || c.desc.endsWith("[Z")) facade = c.owner;
                changed++;
            }
            if (facade != null) changed += stores(node, m, facade, h);
        }
        return changed;
    }

    private static int stores(ClassNode node, MethodNode m, String facade, Hierarchy h) {
        if (!h.find(facade).hasMethod(STORE, STORE_DESC)) return 0;
        // the class the facade stands for: <version's prefix>facade/net/... is <host's prefix>net/...
        String self = h.version().linkPrefix() + facade.substring((h.version().shimPrefix() + "facade/").length());
        String ownDesc = "(Ljava/lang/Object;IIL" + self + ";)V";
        boolean constructor = m.name.equals("<init>") && h.isSubclassOf(node.name, self) && h.find(facade).hasMethod(STORE, ownDesc);
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null && constructor; i = i.getNext()) {
            if (i instanceof VarInsnNode v && v.getOpcode() == Opcodes.ASTORE && v.var == 0) constructor = false; // local 0 is no longer the block
        }
        boolean made = false; // super(...) or this(...) has run: before that the block may not be handed to anyone
        int others = 0; // objects of the same two classes being made inside its arguments
        int changed = 0;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (constructor && !made) {
                if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && (t.desc.equals(node.superName) || t.desc.equals(node.name))) others++;
                if (i instanceof MethodInsnNode c && c.name.equals("<init>") && (c.owner.equals(node.superName) || c.owner.equals(node.name)) && others-- == 0) made = true;
            }
            // BASTORE is the store of a byte[] too: mcc$store looks at the array it gets
            if (i.getOpcode() != Opcodes.IASTORE && i.getOpcode() != Opcodes.BASTORE) continue;
            MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, facade, STORE, made ? ownDesc : STORE_DESC, false);
            if (made) {
                m.instructions.insertBefore(i, new VarInsnNode(Opcodes.ALOAD, 0));
                m.maxStack++;
            }
            m.instructions.set(i, call);
            i = call;
            changed++;
        }
        return changed;
    }
}
