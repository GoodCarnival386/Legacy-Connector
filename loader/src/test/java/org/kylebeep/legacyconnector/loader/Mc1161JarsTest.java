package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.ForwardStage;

/** Recognition of Forge 1.16.1 jars ({@link Mc1161Jars}): source version 1.16.1, hosted as 1.20.1 after forward stages A01, A1 to C. */
class Mc1161JarsTest {
    @TempDir
    Path dir;

    @AfterEach
    void clearSwitch() {
        System.clearProperty(LoaderFlags.MC1161.property());
    }

    private static String toml(String loaderVersion, String forgeRange, String mcRange) {
        StringBuilder sb = new StringBuilder();
        sb.append("modLoader=\"javafml\"\n");
        if (loaderVersion != null) sb.append("loaderVersion=\"").append(loaderVersion).append("\"\n");
        sb.append("license=\"MIT\"\n[[mods]]\nmodId=\"examplemod\"\nversion=\"1.0\"\ndisplayName=\"Example\"\n");
        if (forgeRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"forge\"\nmandatory=true\nversionRange=\"").append(forgeRange).append("\"\n");
        if (mcRange != null) sb.append("[[dependencies.examplemod]]\nmodId=\"minecraft\"\nmandatory=true\nversionRange=\"").append(mcRange).append("\"\n");
        return sb.toString();
    }

    private Path jar(String name, String toml, String classRef) throws IOException {
        Path p = dir.resolve(name);
        Files.createDirectories(p.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            out.write(toml.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(exampleClass(classRef == null ? "net/minecraft/item/Item" : classRef, null));
            out.closeEntry();
        }
        return p;
    }

    /** A class that references {@code classRef} (a class entry: {@code new}) and holds {@code string} only as a string constant, if given. */
    private static byte[] exampleClass(String classRef, String string) {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_8, org.objectweb.asm.Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        org.objectweb.asm.MethodVisitor mv = cw.visitMethod(org.objectweb.asm.Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        mv.visitCode();
        if (string != null) {
            mv.visitLdcInsn(string);
            mv.visitInsn(org.objectweb.asm.Opcodes.POP);
        }
        mv.visitTypeInsn(org.objectweb.asm.Opcodes.NEW, classRef);
        mv.visitInsn(org.objectweb.asm.Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static LegacyJar inspect(Path p) throws IOException {
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return LegacyJarInspector.inspectForge1201(zip, p);
        }
    }

    private LegacyVersion source(String name, String forge, String mc, String classRef) throws IOException {
        LegacyJar jar = inspect(jar(name, toml("[32,)", forge, mc), classRef));
        return jar.sourceVersion;
    }

    @Test
    void rangeOfOnly1161IsA1161Jar() throws IOException {
        assertEquals(LegacyVersion.V1_16_1, source("a.jar", "[32.0.0,)", "[1.16.1]", null));
        assertEquals(LegacyVersion.V1_16_1, source("b.jar", "[32.0.0,)", "[1.16, 1.16.2)", null));
    }

    @Test
    void forge32WithAWideRangeIsA1161Jar() throws IOException {
        assertEquals(LegacyVersion.V1_16_1, source("c.jar", "[32.0,)", "[1.16.1,1.17]", null));
        assertEquals(LegacyVersion.V1_16_1, source("d.jar", "[32.0,)", null, null));
    }

    @Test
    void whatUsesAClass1162AddedIsNot() throws IOException {
        assertEquals(LegacyVersion.V1_16_5, source("e.jar", "[32.0,)", "[1.16.1,)", "net/minecraft/world/biome/MobSpawnInfo"));
    }

    /** A range open to the front ({@code [1.15.2,)}) and a Forge 31 bound: a class name only 1.16.1's MCP names have decides. */
    @Test
    void anOpenRangeWithA1161ClassNameIsA1161Jar() throws IOException {
        org.junit.jupiter.api.Assumptions.assumeTrue(org.kylebeep.legacyconnector.loader.transform.Mcp1165Names.get("1.16.1").available());
        assertEquals(LegacyVersion.V1_16_1, source("i.jar", "[31,)", "[1.15.2,)", "net/minecraft/util/text/TextProcessing$ICharacterConsumer"));
    }

    @Test
    void later116IsNot() throws IOException {
        assertEquals(LegacyVersion.V1_16_5, source("f.jar", "[36,)", "[1.16.5]", null));
        assertEquals(LegacyVersion.V1_16_5, source("g.jar", "[35,)", "[1.16.4,)", null));
    }

    @Test
    void switchedOffItIsA1165Jar() throws IOException {
        System.setProperty(LoaderFlags.MC1161.property(), "false");
        assertEquals(LegacyVersion.V1_16_5, source("h.jar", "[32.0.0,)", "[1.16.1]", null));
    }

    @Test
    void itsChainIsStagesA01ToD() {
        assertEquals(java.util.List.of(ForwardStage.A01_1161, ForwardStage.A1_1165, ForwardStage.A2_1171, ForwardStage.B_1182, ForwardStage.C_1192, ForwardStage.D_1201),
                ForwardStage.chainFrom("1.16.1"));
    }
}
