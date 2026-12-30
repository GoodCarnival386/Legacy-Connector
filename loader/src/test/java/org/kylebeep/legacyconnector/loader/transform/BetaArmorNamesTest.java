package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.mapping.BetaMappings;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A Beta jar's own copy of the player renderer is dropped; the armor sets it adds to the game's list are kept for the runtime. */
class BetaArmorNamesTest implements Opcodes {
    private static byte[] renderer(String owner, String... names) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(V1_5, ACC_PUBLIC, owner, null, "java/lang/Object", null);
        w.visitField(ACC_PRIVATE | ACC_STATIC, "i", "[Ljava/lang/String;", null, null).visitEnd();
        var m = w.visitMethod(ACC_STATIC, "<clinit>", "()V", null, null);
        m.visitCode();
        m.visitIntInsn(BIPUSH, names.length);
        m.visitTypeInsn(ANEWARRAY, "java/lang/String");
        for (int i = 0; i < names.length; i++) {
            m.visitInsn(DUP);
            m.visitIntInsn(BIPUSH, i);
            m.visitLdcInsn(names[i]);
            m.visitInsn(AASTORE);
        }
        m.visitFieldInsn(PUTSTATIC, owner, "i", "[Ljava/lang/String;");
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Map<String, byte[]> resourcesOf(String... names) {
        String owner = BetaMappings.get().side(BetaMappings.Side.CLIENT).officialByNamed.get("net/minecraft/client/render/entity/PlayerEntityRenderer");
        assertNotNull(owner, "generated Beta names available");
        Map<String, byte[]> classes = new LinkedHashMap<>(), resources = new HashMap<>();
        classes.put(owner, renderer(owner, names));
        BetaDeobfuscator.apply(new LegacyJar(Path.of("armor-names.jar")), classes, resources, ShimIndex.empty());
        assertTrue(classes.isEmpty(), "the copy itself is dropped");
        return resources;
    }

    @Test
    void theSetsAJarAddsAreKeptByTheirPlaceInTheList() {
        byte[] kept = resourcesOf("cloth", "chain", "iron", "diamond", "gold", "suit").get(BetaDeobfuscator.ARMOR_NAMES);
        assertNotNull(kept);
        assertEquals("cloth\nchain\niron\ndiamond\ngold\nsuit", new String(kept, StandardCharsets.UTF_8));
    }

    @Test
    void aCopyWithTheGamesOwnListLeavesNothing() {
        assertFalse(resourcesOf("cloth", "chain", "iron", "diamond", "gold").containsKey(BetaDeobfuscator.ARMOR_NAMES));
    }
}
