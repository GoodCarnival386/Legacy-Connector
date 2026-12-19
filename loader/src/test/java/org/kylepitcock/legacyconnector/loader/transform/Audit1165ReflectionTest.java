package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.audit.TranslationAudit;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** The translation audit of 1.16 SRG ids in string constants (reflection by name): what the link survey cannot see. */
class Audit1165ReflectionTest implements Opcodes {
    private final Mcp1165Names names = new Mcp1165Names(Map.of("net/minecraft/world/gen/FlatGenerationSettings", "net/minecraft/world/level/levelgen/flat/FlatLevelGeneratorSettings"), Map.of(
            "field_202247_j", "STRUCTURE_FEATURES",       // gone in 1.21.1, answered by a reflected stand-in
            "field_70170_p", "level",                     // still a 1.21.1 field
            "field_195988_c", "color1",                   // gone, answered by the helper of its access row ($get$color1)
            "field_99999_x", "legacyOnlyFieldName",       // gone, nothing answers it
            "func_99999_y_", "legacyOnlyMethodName"));

    @Test
    void reflectedNamesWithoutA121MemberAreReported(@TempDir Path dir) throws IOException {
        byte[] c = constants("field_202247_j", "field_70170_p", "field_195988_c", "field_99999_x", "func_99999_y_", "field_11111_q", "not an id");
        Path jar = dir.resolve("o.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod/Refl.class"));
            z.write(c);
            z.closeEntry();
        }
        TranslationAudit.Result r = Audit1201.runOriginal1165(jar, names);
        assertTrue(has(r, "legacyOnlyFieldName"), r.findings.toString());
        assertTrue(has(r, "legacyOnlyMethodName()"), r.findings.toString());
        assertTrue(has(r, "field_11111_q  [no 1.16.5 mapping"), r.findings.toString());
        assertFalse(has(r, "STRUCTURE_FEATURES"), r.findings.toString());
        assertFalse(has(r, "level  ["), r.findings.toString());
        assertFalse(has(r, "color1  ["), r.findings.toString());
    }

    private static byte[] constants(String... values) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(V17, ACC_PUBLIC, "mod/Refl", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "go", "()V", null, null);
        m.visitCode();
        for (String v : values) {
            m.visitLdcInsn(v);
            m.visitInsn(POP);
        }
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static boolean has(TranslationAudit.Result r, String part) {
        var m = r.findings.get(TranslationAudit.REFLECT_UNRESOLVED);
        return m != null && m.keySet().stream().anyMatch(k -> k.contains(part));
    }
}
