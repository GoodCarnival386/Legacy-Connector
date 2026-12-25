package org.kylebeep.legacyconnector.loader.fabric;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnonymousTargetTest {
    private static final String OUTER = "net/minecraft/world/Menu";

    private static void put(ZipOutputStream zip, String name, boolean inCtor, String... inners) throws IOException {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (inCtor) w.visitOuterClass(OUTER, "<init>", "()V");
        for (String inner : inners) w.visitInnerClass(inner, null, null, 0);
        w.visitEnd();
        zip.putNextEntry(new ZipEntry(name + ".class"));
        zip.write(w.toByteArray());
    }

    private static int changed(GameCode game, String target) {
        ClassNode mixin = new ClassNode();
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("targets", new ArrayList<>(List.of(target))));
        mixin.invisibleAnnotations = new ArrayList<>(List.of(a));
        int[] changed = {0};
        ConnectorMixins.keepAnonymousTarget(mixin, game, changed);
        assertEquals(changed[0] == 1 ? 4 : 2, a.values.size());
        return changed[0];
    }

    /** Only an anonymous class with a sibling of the same method is what the adapter moves; only that one gets the empty value. */
    @Test
    void anonymousClassWithASiblingKeepsItsNumber(@TempDir Path dir) throws IOException {
        Path jar = dir.resolve("game.jar");
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            String one = OUTER + "$1", two = OUTER + "$2", field = OUTER + "$3";
            put(zip, OUTER, false, one, two, field);
            put(zip, one, true);
            put(zip, two, true);
            put(zip, field, false);
        }
        try (GameCode game = new GameCode(jar, jar)) {
            assertEquals(1, changed(game, OUTER + "$2"));
            assertEquals(0, changed(game, OUTER + "$3"), "a field initializer's class has no method");
            assertEquals(0, changed(game, OUTER), "not anonymous");
            assertEquals(0, changed(game, OUTER + "$9"), "not there: the adapter may look for it");
        }
    }
}
