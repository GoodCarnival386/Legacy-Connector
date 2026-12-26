package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

class ScannedMixinPackage1201Test {
    private static Map<String, byte[]> classes() {
        Map<String, byte[]> m = new HashMap<>();
        m.put("a/mixin/Given.class", new byte[0]);
        m.put("a/mixin/Kept.class", new byte[0]);
        return m;
    }

    @Test
    void aGivenUpAccessorTheJarStillNamesStaysAsAnEmptyMixin() {
        ClassNode accessor = new ClassNode();
        accessor.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, "a/mixin/Given", null, "java/lang/Object", null);
        accessor.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "gone", "()I", null, null);
        AnnotationNode mark = new AnnotationNode(Mixin1201.GIVEN_UP);
        mark.values = List.of("value", List.of(org.objectweb.asm.Type.getObjectType("a/Target")));
        accessor.invisibleAnnotations = new java.util.ArrayList<>(List.of(mark));
        ClassWriter writer = new ClassWriter(0);
        accessor.accept(writer);
        Map<String, byte[]> classes = classes();
        classes.put("a/mixin/Given.class", writer.toByteArray());
        classes.put("a/User.class", "La/mixin/Given;".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
        Forge1201Transformer.removeGivenUpFromScannedPackage("{\"package\":\"a.mixin\",\"plugin\":\"a.Plugin\"}", classes, Set.of("a/mixin/Given"));
        ClassNode kept = new ClassNode();
        new ClassReader(classes.get("a/mixin/Given.class")).accept(kept, 0);
        assertEquals(0, kept.methods.size());
        assertEquals(Mixin1201.MIXIN, kept.invisibleAnnotations.get(0).desc);
        assertEquals(List.of("targets", List.of("a.Target")), kept.invisibleAnnotations.get(0).values);
    }

    @Test
    void aGivenUpClassLeavesOnlyAPackageThePluginScans() {
        Map<String, byte[]> scanned = classes();
        Forge1201Transformer.removeGivenUpFromScannedPackage("{\"package\":\"a.mixin\",\"plugin\":\"a.Plugin\"}", scanned, Set.of("a/mixin/Given"));
        assertEquals(Set.of("a/mixin/Kept.class"), scanned.keySet());
        Map<String, byte[]> listed = classes();
        Forge1201Transformer.removeGivenUpFromScannedPackage("{\"package\":\"a.mixin\",\"plugin\":\"a.Plugin\",\"mixins\":[\"Kept\"]}", listed, Set.of("a/mixin/Given"));
        assertEquals(2, listed.size());
    }
}
