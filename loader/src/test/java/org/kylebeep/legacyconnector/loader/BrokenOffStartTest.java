package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.transform.CoremodLists;
import org.kylebeep.legacyconnector.loader.transform.LegacyJarTransformer;
import org.kylebeep.legacyconnector.loader.transform.TranslationDeps;

/** A translation has one file name for every mod set: a start that is broken off half way must not leave one set's answers beside another set's jar. */
class BrokenOffStartTest {
    private static final byte[] A = {1}, B = {2};
    @TempDir Path dir;

    private Path translatedFor(byte[] set) throws IOException {
        Path out = dir.resolve("mod.jar");
        Files.writeString(out, "translated for the first set");
        Files.writeString(out.resolveSibling("mod.jar.synth.txt"), "");
        new TranslationDeps((kind, question) -> null).write(LegacyModLocator.depsFile(out), set, true);
        return out;
    }

    private LegacyJar source() throws IOException {
        Path file = dir.resolve("source.jar");
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(file))) {
            jar.putNextEntry(new ZipEntry("readme.txt"));
            jar.closeEntry();
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_7_10;
        return jar;
    }

    @Test void aNewJarNeverLiesBesideTheOldAnswers() throws Exception {
        Path out = translatedFor(A);
        assertTrue(TranslationDeps.sameSet(LegacyModLocator.depsFile(out), A));
        // the other set translates the mod; the start ends before the locator writes the files that go with the jar
        try (TranslationPool pool = new TranslationPool(new LegacyJarTransformer(new ShimIndex(new java.util.HashMap<>()), getClass().getClassLoader()), 2)) {
            LegacyJar jar = source();
            pool.submit(jar, out, Map.of());
            pool.take(jar, out, Map.of());
        }
        assertTrue(Files.size(out) > 0 && Files.readAllBytes(out)[0] == 'P', "the new jar is in place");
        assertFalse(TranslationDeps.sameSet(LegacyModLocator.depsFile(out), A), "the first set must not take it for its own");
        assertEquals("(no dependency file)", TranslationDeps.mismatch(LegacyModLocator.depsFile(out), (kind, question) -> null, A));
        assertFalse(Files.exists(out.resolveSibling("mod.jar.synth.txt")));
    }

    @Test void aFetchThatFailsHalfWayLeavesNoAnswers() throws Exception {
        Path other = Files.createDirectories(dir.resolve("other"));
        Path src = other.resolve("mod.jar");
        Files.writeString(src, "translated for the second set");
        Files.writeString(other.resolve("mod.jar.synth.txt"), "");
        new TranslationDeps((kind, question) -> null).write(LegacyModLocator.depsFile(src), B, true);
        SharedCache shared = new SharedCache(dir.resolve("shared"));
        assertTrue(shared.publish("k", LegacyModLocator.sharedParts(src)));

        Path out = translatedFor(A);
        Map<String, Path> parts = LegacyModLocator.sharedParts(out);
        // the disk refuses the last file but one: a folder with something in it stands where it belongs
        Path blocked = dir.resolve("blocked");
        Files.createDirectories(blocked.resolve("x"));
        Map<String, Path> broken = new java.util.LinkedHashMap<>(parts);
        broken.put("jar", blocked);
        assertFalse(shared.fetch("k", broken));
        assertFalse(Files.exists(LegacyModLocator.depsFile(out)), "gone before the first file is replaced");

        assertTrue(shared.fetch("k", parts));
        assertTrue(TranslationDeps.sameSet(LegacyModLocator.depsFile(out), B));
    }

    @Test void aNewReportDoesNotChangeTheSharedEntry() throws Exception {
        Path src = translatedFor(B);
        for (String part : new String[] {"links", "risk"}) Files.writeString(LegacyModLocator.sharedParts(src).get(part), "shared");
        SharedCache shared = new SharedCache(dir.resolve("shared"));
        assertTrue(shared.publish("k", LegacyModLocator.sharedParts(src)));
        Map<String, Path> mine = LegacyModLocator.sharedParts(Files.createDirectories(dir.resolve("mine")).resolve("mod.jar"));
        assertTrue(shared.fetch("k", mine));

        LegacyModLocator.forget(mine.get("jar"));
        for (String part : new String[] {"links", "risk"}) Files.writeString(mine.get(part), "of the new translation");

        Map<String, Path> other = LegacyModLocator.sharedParts(Files.createDirectories(dir.resolve("other")).resolve("mod.jar"));
        assertTrue(shared.fetch("k", other), "the entry is as it was published");
        assertEquals("shared", Files.readString(other.get("links")));
    }

    @Test void theListsOfABrokenOffStartAreNotThoseOfTheSet() throws Exception {
        CoremodLists first = new CoremodLists(dir), second = new CoremodLists(dir);
        assertFalse(first.current("1.7.10"), "no set known yet");
        first.sets(Map.of(LegacyVersion.V1_7_10, A));
        second.sets(Map.of(LegacyVersion.V1_7_10, B));
        first.begin("1.7.10");
        first.done("1.7.10");
        assertTrue(first.current("1.7.10"));
        second.begin("1.7.10"); // and broken off
        assertFalse(first.current("1.7.10"));
        second.done("1.7.10"); // or finished, but no translation followed
        assertFalse(first.current("1.7.10"));
        assertTrue(second.current("1.7.10"));
    }

    @Test void listsFollowOnlyTheVersionsWhoseCoremodsRunTogether() throws Exception {
        CoremodLists lists = new CoremodLists(dir), more = new CoremodLists(dir);
        lists.sets(Map.of(LegacyVersion.V1_7_10, A));
        lists.done("1.7.10");
        more.sets(Map.of(LegacyVersion.V1_7_10, A, LegacyVersion.V1_20_1, B, LegacyVersion.V1_12_2, B));
        assertTrue(more.current("1.7.10"), "a mod of a version with other coremods changes nothing here");
        lists.sets(Map.of(LegacyVersion.V1_6_4, A));
        lists.done("1.6.4");
        more.sets(Map.of(LegacyVersion.V1_6_4, A, LegacyVersion.V1_5_2, B));
        assertFalse(more.current("1.6.4"), "1.5.2 coremods run in the 1.6.4 loader");
    }
}
