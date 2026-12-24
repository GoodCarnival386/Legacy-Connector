package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.mapping.SrgMojangTable;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A jar without a usable {@code minecraft} range belongs to the version whose table has all the SRG ids its classes name. */
class SrgIdVersionTest {
    /** Ids that only 1.17.1, only 1.20.1, and every version from 1.17.1 to 1.20.1 has, taken from the tables themselves. */
    private static String only1171, other1171, only1201, other1201, shared;

    @TempDir
    Path dir;

    @BeforeAll
    static void ids() throws IOException {
        Predicate<String> in1201 = SrgMojangTable.load()::containsKey, in1182 = id -> SrgMojangTable.has("1.18.2", id), in1192 = id -> SrgMojangTable.has("1.19.2", id),
                in1171 = id -> SrgMojangTable.has("1.17.1", id);
        only1171 = first("1.17.1", in1182.or(in1192).or(in1201).negate());
        other1171 = first("1.17.1", in1182.or(in1192).or(in1201).or(only1171::equals).negate());
        only1201 = first("1.20.1", in1171.or(in1182).or(in1192).negate());
        other1201 = first("1.20.1", in1171.or(in1182).or(in1192).or(only1201::equals).negate());
        shared = first("1.17.1", in1182.and(in1192).and(in1201));
    }

    private static String first(String version, Predicate<String> test) throws IOException {
        try (var in = SrgIdVersion.class.getClassLoader().getResourceAsStream("legacyconnector/mappings/" + version + "/srg-mojang.tsv")) {
            assertNotNull(in, "table of " + version);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(l -> l.substring(0, l.indexOf('\t'))).filter(id -> id.startsWith("m_")).filter(test)
                    .findFirst().orElseThrow();
        }
    }

    private Path jar(String name, String toml, String... ids) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "call", "()V", null, null);
        mv.visitCode();
        for (String id : ids) mv.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/Util", id, "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        Path p = dir.resolve(name);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(cw.toByteArray());
            out.closeEntry();
            if (toml != null) {
                out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
                out.write(toml.getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return p;
    }

    private static LegacyVersion better(Path jar, LegacyVersion chosen, String mc, int forge) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            SrgIdVersion.Found found = SrgIdVersion.better(zip, jar, chosen, mc, forge);
            return found == null ? null : found.version();
        }
    }

    @Test
    void theIdsCorrectAVersionThatLacksThem() throws IOException {
        Path jar = jar("mod.jar", null, shared, only1171, other1171);
        for (LegacyVersion chosen : List.of(LegacyVersion.V1_18_2, LegacyVersion.V1_19_2, LegacyVersion.V1_20_1))
            assertEquals(LegacyVersion.V1_17_1, better(jar, chosen, null, -1), chosen.id());
        assertNull(better(jar, LegacyVersion.V1_17_1, null, -1));
        assertEquals(LegacyVersion.V1_20_1, better(jar("new.jar", null, only1201, other1201), LegacyVersion.V1_19_2, "*", -1));
    }

    @Test
    void aRangeThatNamesTheVersionAndIdsOfNoSingleVersionChangeNothing() throws IOException {
        assertNull(better(jar("mod.jar", null, only1171, other1171), LegacyVersion.V1_19_2, "[1.19.2]", 43));
        assertNull(better(jar("both.jar", null, only1171, other1171, only1201, other1201), LegacyVersion.V1_19_2, null, -1), "code for several versions");
        assertNull(better(jar("one.jar", null, shared, only1171), LegacyVersion.V1_19_2, null, -1), "one id is not enough");
        assertNull(better(jar("none.jar", null), LegacyVersion.V1_19_2, null, -1), "no ids");
        assertNull(better(jar("older.jar", null, only1171, other1171, "func_1_a"), LegacyVersion.V1_20_1, null, -1), "code for 1.16.5 as well");
    }

    @Test
    void theFolderThenTheFileNameDecideBetweenVersionsThatFit() throws IOException {
        assertNull(better(jar("mod-1.18.jar", null, shared), LegacyVersion.V1_19_2, null, -1), "the mod's own version");
        assertEquals(LegacyVersion.V1_17_1, better(jar("mod-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_19_2, null, -1));
        assertEquals(LegacyVersion.V1_18_2, better(jar("1.18.2/mod-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_19_2, null, -1));
        assertNull(better(jar("later-1.17.1-2.0.jar", null, shared), LegacyVersion.V1_19_2, null, 43), "it asks for a Forge 1.17.1 never had");
    }

    @Test
    void theInspectorAsksIt() throws IOException {
        String toml = "modLoader=\"javafml\"\nloaderVersion=\"[20,)\"\nlicense=\"x\"\n[[mods]]\nmodId=\"example\"\nversion=\"1\"\n";
        assertEquals(LegacyVersion.V1_17_1, LegacyJarInspector.inspect(jar("plain.jar", toml, shared, only1171, other1171)).sourceVersion);
        assertNull(LegacyJarInspector.inspect(jar("plain2.jar", toml, shared, only1201, other1201)).sourceVersion);
    }
}
