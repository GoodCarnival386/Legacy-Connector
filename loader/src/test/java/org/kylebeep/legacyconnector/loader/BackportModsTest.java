package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Back-ports of features Minecraft 1.21.1 has ({@code backport-mods.tsv}): left out by default, by mod id and compared version; the pack can load them. */
class BackportModsTest {
    @BeforeEach
    @AfterEach
    void defaults() {
        load("false");
    }

    private static void load(String value) {
        Properties p = new Properties();
        p.setProperty(BackportMods.KEY, value);
        LibraryBridges.applyUserConfig(p);
    }

    private static LegacyJar jar(LegacyVersion version, String... idsAndVersions) {
        LegacyJar j = new LegacyJar(Path.of("mod.jar"));
        j.version = version;
        for (int i = 0; i < idsAndVersions.length; i += 2) {
            LegacyModDecl m = new LegacyModDecl();
            m.legacyId = idsAndVersions[i];
            m.version = idsAndVersions[i + 1];
            j.mods.add(m);
        }
        return j;
    }

    @Test
    void theTableIsWellFormed() {
        Set<String> known = new java.util.HashSet<>();
        for (LegacyVersion v : LegacyVersion.values()) known.add(v.id());
        assertFalse(BackportMods.table().isEmpty());
        for (BackportMods.Row r : BackportMods.table().values()) {
            assertEquals(r.id(), r.id().toLowerCase(Locale.ROOT));
            assertTrue(known.containsAll(r.versions()), r.id() + " " + r.versions());
            assertFalse(r.checked().isEmpty() || r.checked().contains(""), r.id());
            assertFalse(r.content().isBlank(), r.id());
            assertFalse(LibraryBridges.engineMods().containsKey(r.id()), r.id() + " is on both lists");
        }
    }

    @Test
    void aComparedVersionIsLeftOutAndTheReasonNamesTheSwitch() {
        LegacyJar j = jar(LegacyVersion.V1_7_10, "EtFuturum", "2.6.2");
        String reason = LibraryBridges.obsoleteReason(j);
        assertNotNull(reason);
        assertTrue(reason.contains("Minecraft 1.21.1 has") && reason.contains("mods.loadBackports = etfuturum"), reason);
        assertNull(BackportMods.uncheckedNote(j));
    }

    @Test
    void thePackCanLoadAllOrSome() {
        LegacyJar a = jar(LegacyVersion.V1_7_10, "etfuturum", "2.6.2"), b = jar(LegacyVersion.V1_12_2, "crossbow", "1.2.0");
        load("true");
        assertNull(LibraryBridges.obsoleteReason(a));
        assertNull(LibraryBridges.obsoleteReason(b));
        load("other, EtFuturum");
        assertNull(LibraryBridges.obsoleteReason(a));
        assertNotNull(LibraryBridges.obsoleteReason(b));
    }

    @Test
    void anotherVersionLoadsWithANote() {
        LegacyJar j = jar(LegacyVersion.V1_7_10, "etfuturum", "99.0");
        assertNull(LibraryBridges.obsoleteReason(j));
        assertTrue(BackportMods.uncheckedNote(j).contains("99.0"));
        load("etfuturum");
        assertNull(BackportMods.uncheckedNote(j), "the pack asked for it");
        load("false");
        // no version in the jar, another Minecraft version, a second mod in the jar: not matched
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_7_10, "etfuturum", null)));
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_12_2, "etfuturum", "2.6.2")));
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_7_10, "etfuturum", "2.6.2", "somethingelse", "1")));
    }

    @Test
    void aBuildWithNewerFeaturesOnAnotherMinecraftVersionLoads() {
        LegacyJar old = jar(LegacyVersion.V1_20_1, "copperandtuffbackport", "1.2");
        old.sourceVersion = LegacyVersion.V1_19_2;
        assertNotNull(LibraryBridges.obsoleteReason(old));
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_20_1, "copperandtuffbackport", "1.3.0")));
    }

    private static byte[] cls(String name, String superName) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, superName, null);
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code name>super} per class. */
    private static Path zip(Path file, String... classes) throws Exception {
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            for (String c : classes) {
                String[] p = c.split(">");
                out.putNextEntry(new ZipEntry(p[0] + ".class"));
                out.write(cls(p[0], p[1]));
                out.closeEntry();
            }
        }
        return file;
    }

    @Test
    void aJarThatOnlyHoldsItsClassesLoadsAndARequirementCountsWhenItsCodeIsUsed(@TempDir Path dir) throws Exception {
        LegacyJar backport = jar(LegacyVersion.V1_7_10, "etfuturum", "2.6.2");
        backport.path = zip(dir.resolve("backport.jar"), "a/Api>java/lang/Object", "a/Other>java/lang/Object");
        LegacyJar user = jar(LegacyVersion.V1_7_10, "user", "1");
        user.path = zip(dir.resolve("user.jar"), "b/Mod>a/Api");
        LegacyJar bundled = jar(LegacyVersion.V1_7_10, "bundled", "1");
        bundled.path = zip(dir.resolve("bundled.jar"), "b/Mod>a/Api", "a/Api>java/lang/Object");
        LegacyJar nameOnly = jar(LegacyVersion.V1_7_10, "nameonly", "1");
        nameOnly.path = zip(dir.resolve("nameonly.jar"), "c/Mod>java/lang/Object");
        LegacyJar optional = jar(LegacyVersion.V1_7_10, "optional", "1");
        optional.path = zip(dir.resolve("optional.jar"), "d/Mod>a/Api");
        for (LegacyJar j : List.of(user, bundled, nameOnly)) j.mods.get(0).dependencies = "required-after:etfuturum";
        optional.mods.get(0).dependencies = "after:etfuturum";
        assertNull(LibraryBridges.obsoleteReason(bundled));
        List<LegacyJar> others = List.of(user, bundled, nameOnly, optional), all = List.of(backport, user, bundled, nameOnly, optional);
        var problems = BackportMods.requirements(others, all, true);
        assertEquals(List.of("user"), problems.stream().map(p -> p.mod().legacyId).toList());
        assertTrue(problems.get(0).fatal());
        assertTrue(problems.get(0).message().contains("mods.loadBackports = etfuturum"), problems.get(0).message());
        assertTrue(LegacyDependencies.check(others, LegacyDependencies.presentIds(all, List.of(), Set.of(), List.of()), List.of(), true).isEmpty());
        load("true");
        assertTrue(BackportMods.requirements(others, all, true).isEmpty());
        assertNull(BackportMods.hint("etfuturum"));
    }
}
