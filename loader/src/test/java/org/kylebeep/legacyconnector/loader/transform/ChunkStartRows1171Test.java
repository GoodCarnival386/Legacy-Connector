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

/**
 * {@code chunk.getAllStarts()} and {@code getAllReferences()} answered by structure feature up to 1.17.1, and a mod casts each start to its version's
 * start class, which is a stand-in for those versions. 1.18's start is the game's own class again: its calls stay.
 */
class ChunkStartRows1171Test implements Opcodes {
    private static final String CHUNK = "net/minecraft/world/level/chunk/ChunkAccess", HELPER = "org/kylebeep/legacyconnector/v1_16_5/world/Structures1165";

    @Test
    void theStartsOfAChunkAreThoseOfTheModsVersion() {
        for (String source : List.of("1.16.5", "1.17.1")) {
            assertEquals(HELPER, owner(source, "getAllStarts"), source);
            assertEquals(HELPER, owner(source, "getAllReferences"), source);
        }
        for (String source : List.of("1.18.1", "1.18.2")) {
            assertEquals(CHUNK, owner(source, "getAllStarts"), source);
            assertEquals(CHUNK, owner(source, "getAllReferences"), source);
        }
    }

    private static String owner(String source, String name) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Camp";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "of", "(L" + CHUNK + ";)Ljava/util/Map;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, CHUNK, name, "()Ljava/util/Map;", false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        return ((MethodInsnNode) m.instructions.get(1)).owner;
    }
}
