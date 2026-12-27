package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.transform.CrossVersionPackages;
import org.kylebeep.legacyconnector.loader.transform.ModernLibraries;

/**
 * A mod of another legacy version is replaced by a newer copy with the same class names and no coremod is there: what this version's translations read of it
 * makes the set another one, so they are asked about again. (With a coremod: UnitNamespacesKeyTest.)
 */
class OtherVersionsKeyTest {
    private static final LegacyVersion OLD = LegacyVersion.V1_7_10, NEW = LegacyVersion.V1_12_2, IN_PLACE = LegacyVersion.V1_20_1;
    @TempDir
    Path dir;
    private int n;

    private LegacyJar jar(LegacyVersion version, String text, String access) throws IOException {
        Path p = dir.resolve("mod" + n++ + ".jar");
        try (var out = new JarOutputStream(Files.newOutputStream(p))) {
            for (var e : Map.of("text.txt", text, "META-INF/mod_at.cfg", access).entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey()));
                out.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        LegacyJar j = new LegacyJar(p);
        j.version = version;
        j.accessTransformer = "mod_at.cfg";
        return j;
    }

    private static Map<LegacyVersion, byte[]> set(String crossFit, LegacyJar... jars) throws IOException {
        return LegacyModLocator.modSetDigests(List.of(jars), List.of(jars), List.of(), CrossVersionPackages.NONE, Map.of(), ModernLibraries.NONE, crossFit);
    }

    private static void same(boolean same, LegacyVersion of, Map<LegacyVersion, byte[]> a, Map<LegacyVersion, byte[]> b) {
        if (same) assertArrayEquals(a.get(of), b.get(of), of.id());
        else assertFalse(Arrays.equals(a.get(of), b.get(of)), of.id());
    }

    @Test
    void theAccessTransformersOfEveryJarCount() throws IOException {
        LegacyJar lib = jar(OLD, "lib", ""), newest = jar(IN_PLACE, "newest", "");
        LegacyJar magic = jar(NEW, "1", "public lib.Api hidden\npublic lib.Other"), more = jar(NEW, "2", "public lib.More");
        Map<LegacyVersion, byte[]> before = set("", lib, newest, magic, more);
        Map<LegacyVersion, byte[]> otherText = set("", lib, newest, jar(NEW, "3", "public lib.Other\npublic lib.Api hidden # a note"), more);
        same(true, OLD, before, otherText);
        same(false, NEW, before, otherText);
        Map<LegacyVersion, byte[]> otherAccess = set("", lib, newest, jar(NEW, "1", "public lib.Api\npublic lib.Other"), more);
        same(false, OLD, before, otherAccess);
        same(true, IN_PLACE, before, otherAccess);
        same(true, OLD, before, set("", more, magic, newest, lib));
    }

    @Test
    void theJarsOfOtherFamiliesCountWhileCallsIntoThemAreBridged() throws IOException {
        LegacyJar lib = jar(OLD, "lib", ""), older = jar(LegacyVersion.V1_6_4, "older", ""), newest = jar(IN_PLACE, "newest", ""), magic = jar(NEW, "1", "");
        for (String fit : List.of("", "fit")) {
            Map<LegacyVersion, byte[]> before = set(fit, lib, older, newest, magic), after = set(fit, lib, older, newest, jar(NEW, "2", ""));
            same(fit.isEmpty(), OLD, before, after);
            same(fit.isEmpty(), LegacyVersion.V1_6_4, before, after);
            same(false, NEW, before, after);
            same(true, IN_PLACE, before, after);
        }
        same(true, OLD, set("fit", lib, older, magic), set("fit", lib, jar(LegacyVersion.V1_6_4, "older 2", ""), magic));
    }
}
