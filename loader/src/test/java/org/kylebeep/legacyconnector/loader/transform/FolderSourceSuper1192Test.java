package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.17 to 1.19.2 subclass of FolderRepositorySource: super(File, PackSource) has no factory to go to, so it becomes 1.21.1's constructor with the missing arguments. */
class FolderSourceSuper1192Test implements Opcodes {
    private static final String SOURCE = "net/minecraft/server/packs/repository/FolderRepositorySource";
    private static final String OLD = "(Ljava/io/File;Lnet/minecraft/server/packs/repository/PackSource;)V";

    @Test
    void theSuperCallGetsTheArgumentsOf1211() {
        for (String version : List.of("1.19.2", "1.18.2")) {
            ClassNode n = new ClassNode();
            n.version = V17;
            n.access = ACC_PUBLIC;
            n.name = "test/Source";
            n.superName = SOURCE;
            MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", OLD, null, null);
            init.instructions.add(new VarInsnNode(ALOAD, 0));
            init.instructions.add(new VarInsnNode(ALOAD, 1));
            init.instructions.add(new VarInsnNode(ALOAD, 2));
            init.instructions.add(new MethodInsnNode(INVOKESPECIAL, SOURCE, "<init>", OLD, false));
            init.instructions.add(new InsnNode(RETURN));
            init.maxStack = 3;
            init.maxLocals = 3;
            n.methods.add(init);
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
            MethodInsnNode call = null;
            for (var i : init.instructions) if (i instanceof MethodInsnNode m && m.name.equals("<init>")) call = m;
            assertEquals(INVOKESPECIAL, call.getOpcode(), version);
            assertEquals(SOURCE, call.owner);
            assertEquals("(Ljava/nio/file/Path;Lnet/minecraft/server/packs/PackType;Lnet/minecraft/server/packs/repository/PackSource;"
                    + "Lnet/minecraft/world/level/validation/DirectoryValidator;)V", call.desc);
        }
    }
}
