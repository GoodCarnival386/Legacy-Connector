package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Up to 1.6.4 all mods lay in {@code mods/} itself, and mods looked there for each other: Forestry opens every jar of the folder for its plugins (Extra Bees is
 * one), CodeChickenCore for its libraries. The layer keeps the jars of a version in {@code mods/<version>/}, so a listing of the mods folder names those
 * too: the call goes to {@code compat.jdk.ModsFolder} with the version of the asking jar.
 */
public final class ModsFolderListing {
    private static final String HELPER = "org/kylebeep/legacyconnector/compat/jdk/ModsFolder";
    private static final Map<String, String> CALLS = Map.of(
            "listFiles()[Ljava/io/File;", "(Ljava/io/File;Ljava/lang/String;)[Ljava/io/File;",
            "listFiles(Ljava/io/FilenameFilter;)[Ljava/io/File;", "(Ljava/io/File;Ljava/io/FilenameFilter;Ljava/lang/String;)[Ljava/io/File;",
            "listFiles(Ljava/io/FileFilter;)[Ljava/io/File;", "(Ljava/io/File;Ljava/io/FileFilter;Ljava/lang/String;)[Ljava/io/File;",
            "list()[Ljava/lang/String;", "(Ljava/io/File;Ljava/lang/String;)[Ljava/lang/String;",
            "list(Ljava/io/FilenameFilter;)[Ljava/lang/String;", "(Ljava/io/File;Ljava/io/FilenameFilter;Ljava/lang/String;)[Ljava/lang/String;");

    private ModsFolderListing() {}

    /** Whether jars of this (hosted) version know no folders of versions. */
    public static boolean handles(LegacyVersion hosted) {
        return switch (hosted) {
            case VB1_7_3, V1_4_7, V1_5_2, V1_6_4 -> true;
            default -> false;
        };
    }

    /** @param folder the version folder the asking jar's kind lies in */
    public static int apply(ClassNode node, String folder) {
        int count = 0;
        for (MethodNode m : node.methods) {
            int before = count;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKEVIRTUAL || !call.owner.equals("java/io/File")) continue;
                String desc = CALLS.get(call.name + call.desc);
                if (desc == null) continue;
                m.instructions.insertBefore(call, new LdcInsnNode(folder));
                MethodInsnNode replacement = new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, call.name, desc, false);
                m.instructions.set(call, replacement);
                insn = replacement;
                count++;
            }
            if (count > before) m.maxStack++;
        }
        return count;
    }
}
