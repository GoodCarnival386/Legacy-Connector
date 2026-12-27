package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Jars whose accepted versions span several of 1.8.9 to 1.12.2: the version mcmod.info or the folder names is the one they were built for. */
class BuiltFor1122Test {
    @TempDir Path dir;

    private static final LegacyVersion V8 = LegacyVersion.V1_8_9, V9 = LegacyVersion.V1_9_4, V10 = LegacyVersion.V1_10_2, V11 = LegacyVersion.V1_11_2;

    @BeforeEach
    @AfterEach
    void reset() {
        for (String p : new String[] {Mc189Jars.PROPERTY, Mc194Jars.PROPERTY, Mc1102Jars.PROPERTY, Mc1112Jars.PROPERTY}) System.clearProperty(p);
        Mc189Jars.configure(new Properties());
        Mc194Jars.configure(new Properties());
        Mc1102Jars.configure(new Properties());
        Mc1112Jars.configure(new Properties());
    }

    private LegacyVersion source(String folder, String accepted, String mcversion, String uses) throws Exception {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "testmod/Main", null, "java/lang/Object", null);
        var mod = cw.visitAnnotation("Lnet/minecraftforge/fml/common/Mod;", true);
        mod.visit("modid", "testmod");
        mod.visit("acceptedMinecraftVersions", accepted);
        mod.visitEnd();
        cw.visitField(Opcodes.ACC_PUBLIC, "item", "Lnet/minecraft/item/Item;", null, null).visitEnd();
        if (uses != null) cw.visitField(Opcodes.ACC_PUBLIC, "used", "L" + uses + ";", null, null).visitEnd();
        cw.visitEnd();
        Path at = Files.createDirectories(dir.resolve(folder)).resolve("testmod.jar");
        try (var zip = new ZipOutputStream(Files.newOutputStream(at))) {
            zip.putNextEntry(new ZipEntry("testmod/Main.class"));
            zip.write(cw.toByteArray());
            if (mcversion != null) {
                zip.putNextEntry(new ZipEntry("mcmod.info"));
                zip.write(("[{\"modid\":\"testmod\",\"mcversion\":\"" + mcversion + "\"}]").getBytes(StandardCharsets.UTF_8));
            }
        }
        LegacyJar read = LegacyJarInspector.inspect(at);
        assertEquals(LegacyVersion.V1_12_2, read.version);
        return read.sourceVersion;
    }

    @Test
    void theNamedVersionIsTheOneItWasBuiltFor() throws Exception {
        assertEquals(V11, source("mods", "[1.11.2,)", "1.11.2", null));
        assertEquals(V10, source("mods", "[1.10.2,)", "1.10.2", null));
        assertEquals(V9, source("mods", "[1.9.4,1.10.2]", "1.9.4", null));
        assertEquals(V8, source("mods", "[1.8.9,1.12.2]", "1.8.9", null));
        assertEquals(V10, source("mods", "[1.9.4,1.10.2]", "1.10.2", null));
    }

    @Test
    void theFolderSpeaksWhenNothingIsNamed() throws Exception {
        assertEquals(V11, source("1.11.2", "[1.11.2,)", null, null));
        assertEquals(V10, source("1.10.2", "[1.10,)", "${mcversion}", null));
        assertNull(source("mods", "[1.11.2,)", null, null), "nothing tells: the range includes 1.12.2");
    }

    @Test
    void namesOfALaterVersionContradict() throws Exception {
        assertNull(source("mods", "[1.11.2,1.12.2]", "1.11.2", "net/minecraft/client/util/ITooltipFlag"));
        assertNull(source("1.10.2", "[1.10.2,)", null, "net/minecraft/util/NonNullList"));
        assertNull(source("1.8.9", "[1.8,1.12.2]", null, "net/minecraft/util/math/BlockPos"));
        assertEquals(V11, source("mods", "[1.11.2,)", "1.11.2", "net/minecraft/util/NonNullList"), "1.11 has it");
    }

    @Test
    void aVersionThatIsNotAcceptedOrOneOfSeveralSaysNothing() throws Exception {
        assertNull(source("mods", "[1.11,)", "1.12.2", null));
        assertNull(source("mods", "[1.9,)", "1.9-1.12.2", null));
        assertNull(source("mods", "[1.11.2,)", "1.7.10", null));
        assertNull(source("mods", "[1.12.2]", "1.11.2", null), "one accepted version declares itself");
    }

    @Test
    void theToggleKeepsTheOldReading() throws Exception {
        System.setProperty(Mc1112Jars.PROPERTY, "false");
        assertNull(source("mods", "[1.11.2,)", "1.11.2", null));
    }

    @Test
    void theFolderIsTheUsersWord() throws Exception {
        assertEquals(V10, source("1.10.2", "[1.9.4,1.10.2]", "1.9.4", null));
        assertEquals(V11, source("1.11.2", "[1.10,1.11.2]", "1.10.2", null));
        assertEquals(V11, source("1.11.2", "[1.10.2,)", "1.10.2", null));
        assertEquals(V9, source("1.9.4", "[1.9,)", "1.10.2", null));
        assertEquals(V11, source("1.10.2", "[1.10,1.11.2]", "1.11.2", null), "as before this rule: a later declared version beats these folders");
        assertNull(source("1.10.2", "[1.10,)", "1.12.2", null));
    }

    @Test
    void aMemberIdOfALaterVersionContradicts() {
        var tables = new java.util.ArrayList<java.util.Set<String>>();
        for (LegacyVersion v : new LegacyVersion[] {V10, V11, LegacyVersion.V1_12_2}) tables.add(org.kylebeep.legacyconnector.loader.mapping.McpMappings.ids(v));
        org.junit.jupiter.api.Assumptions.assumeFalse(tables.stream().anyMatch(java.util.Set::isEmpty), "a build without the names");
        var of12 = new java.util.TreeSet<>(tables.get(2));
        of12.removeAll(tables.get(0));
        of12.removeAll(tables.get(1));
        of12.removeAll(org.kylebeep.legacyconnector.loader.mapping.McpMappings.ids(V9));
        of12.removeAll(org.kylebeep.legacyconnector.loader.mapping.McpMappings.ids(V8));
        assertFalse(of12.isEmpty());
        assertTrue(BuiltFor1122.hasLaterId(java.util.Set.of(of12.first()), V10));
        assertFalse(BuiltFor1122.hasLaterId(java.util.Set.of(tables.get(0).iterator().next()), V10));
        assertFalse(BuiltFor1122.hasLaterId(java.util.Set.of(tables.get(0).iterator().next(), "func_999999_a"), V11), "an id no table names says nothing");
    }
}
