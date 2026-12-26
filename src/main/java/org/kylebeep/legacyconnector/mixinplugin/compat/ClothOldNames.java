package org.kylebeep.legacyconnector.mixinplugin.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The one method of Cloth Config 4 (1.16) that old mods call and the current build does not have: {@code KeyCodeBuilder.setSaveConsumer}, now
 * {@code setKeySaveConsumer}. Every other call of the old mods in the 1.16.5 Fabric set links against Cloth Config 15.
 */
public final class ClothOldNames {
    private ClothOldNames() {}

    public static void add(ClassNode builder) {
        String desc = "(Ljava/util/function/Consumer;)L" + builder.name + ";";
        if (builder.methods.stream().anyMatch(m -> m.name.equals("setSaveConsumer"))
                || builder.methods.stream().noneMatch(m -> m.name.equals("setKeySaveConsumer") && m.desc.equals(desc))) return;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "setSaveConsumer", desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, builder.name, "setKeySaveConsumer", desc, false));
        m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        builder.methods.add(m);
    }
}
