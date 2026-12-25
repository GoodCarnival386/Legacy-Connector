package org.kylebeep.legacyconnector.loader.transform.compat;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD-SPECIFIC FIX (RedPower 2, 1.2.5 and 1.4.7), kept isolated so it is easy to remove. The mod asks the game's lists itself whether the number in its
 * configuration is free. On its first start it takes another where one is not, by a search the layer makes pointless (it finds the same free place for every
 * item, as the layer puts what has a taken number elsewhere), and writes that down; from the second start on it stops with "ItemID 768 exists, autoAssign is
 * disabled". The layer settles taken numbers for every mod, so a number the configuration has is used as it stands.
 */
public final class RedPowerIds {
    private static final Set<String> CLASSES = Set.of("com/eloraam/redpower/core/Config", "eloraam/core/Config");
    private static final Set<String> METHODS = Set.of("getItemID", "getBlockID");
    private static final String DESC = "(Ljava/lang/String;)I";

    private RedPowerIds() {}

    /** The methods changed. */
    public static int apply(ClassNode node) {
        if (!CLASSES.contains(node.name)) return 0;
        String file = node.fields.stream().filter(f -> f.name.equals("config") && f.desc.endsWith("/TagFile;")).map(f -> f.desc).findFirst().orElse(null);
        if (file == null) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (!METHODS.contains(m.name) || !m.desc.equals(DESC) || (m.access & Opcodes.ACC_STATIC) == 0) continue;
            InsnList head = new InsnList();
            LabelNode none = new LabelNode();
            head.add(number(node.name, file));
            head.add(new JumpInsnNode(Opcodes.IFEQ, none));
            head.add(number(node.name, file));
            head.add(new InsnNode(Opcodes.IRETURN));
            head.add(none);
            m.instructions.insert(head);
            m.maxStack = Math.max(m.maxStack, 2);
            changed++;
        }
        return changed;
    }

    private static InsnList number(String owner, String file) {
        InsnList out = new InsnList();
        out.add(new FieldInsnNode(Opcodes.GETSTATIC, owner, "config", file));
        out.add(new VarInsnNode(Opcodes.ALOAD, 0));
        out.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, Type.getType(file).getInternalName(), "getInt", DESC, false));
        return out;
    }
}
