package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.transform.ForwardStage;

/** Recognition of Forge 1.16.5 jars ({@link Mc1165Jars}): source version 1.16.5, hosted as 1.20.1 after forward stages A1, A2, B and C. */
class Mc1165JarsTest {
    @TempDir
    Path dir;

    @AfterEach
    void clearSwitch() {
        System.clearProperty(LoaderFlags.MC1165.property());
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
            // not a real class: the inspector only looks for names in the bytes (constant pool)
            out.write(("Êþº¾ " + (classRef == null ? "net/minecraft/item/Item" : classRef)).getBytes(StandardCharsets.ISO_8859_1));
            out.closeEntry();
        }
        return p;
    }

    private static LegacyJar inspect(Path p) throws IOException {
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return LegacyJarInspector.inspectForge1201(zip, p);
        }
    }

    @Test
    void minecraftRangeOf1165IsA1165Jar() throws IOException {
        LegacyJar j = inspect(jar("a.jar", toml("[36,)", "[36,)", "[1.16.5,1.17)"), null));
        assertNotNull(j);
        assertEquals(LegacyVersion.V1_20_1, j.version);
        assertEquals(LegacyVersion.V1_16_5, j.sourceVersion);
        assertTrue(j.versionEvidence.startsWith("Minecraft 1.16.5, mods.toml depends on minecraft [1.16.5,1.17)"), j.versionEvidence);
    }

    @Test
    void forge36WithoutMinecraftRangeIsA1165Jar() throws IOException {
        LegacyJar j = inspect(jar("b.jar", toml("[36,)", null, null), null));
        assertEquals(LegacyVersion.V1_16_5, j.sourceVersion);
        assertTrue(j.versionEvidence.contains("Forge 36"), j.versionEvidence);
    }

    @Test
    void mcpClassNamesSpeakWhenNothingIsDeclared() throws IOException {
        LegacyJar j = inspect(jar("c.jar", toml("[1,)", null, null), "net/minecraft/util/math/vector/Vector3d"));
        assertEquals(LegacyVersion.V1_16_5, j.sourceVersion);
        assertTrue(j.versionEvidence.contains("Minecraft 1.16 MCP names"), j.versionEvidence);
    }

    @Test
    void laterForgeOrMojangNamesAreNot1165() throws IOException {
        assertNotEquals(LegacyVersion.V1_16_5, inspect(jar("d.jar", toml("[37,)", null, null), "net/minecraft/world/level/Level")).sourceVersion);
        assertNotEquals(LegacyVersion.V1_16_5, inspect(jar("e.jar", toml("[36,)", null, null), "net/minecraft/world/level/Level")).sourceVersion);
        assertNotEquals(LegacyVersion.V1_16_5, inspect(jar("f.jar", toml("[47,)", null, "[1.20.1,1.21)"), null)).sourceVersion);
    }

    @Test
    void switchOff() throws IOException {
        System.setProperty(LoaderFlags.MC1165.property(), "false");
        assertNotEquals(LegacyVersion.V1_16_5, inspect(jar("g.jar", toml("[36,)", "[36,)", "[1.16.5,1.17)"), null)).sourceVersion);
    }

    @Test
    void chainRunsEveryForwardStage() {
        assertEquals(List.of(ForwardStage.A1_1165, ForwardStage.A2_1171, ForwardStage.B_1182, ForwardStage.C_1192, ForwardStage.D_1201),
                ForwardStage.chainFrom("1.16.5"));
    }
}
