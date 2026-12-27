package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Which mods run with their copies of the game's content switched off ({@code mods.disableBackportCopies}). */
class BackportCopiesTest {
    private final List<String> notes = new ArrayList<>();

    private String apply(LegacyVersion mc, String version, String key) {
        Properties p = new Properties();
        if (key != null) p.setProperty(BackportCopies.KEY, key);
        BackportCopies.configure(p);
        notes.clear();
        return BackportCopies.apply(List.of(BackportModsTest.jar(mc, "EtFuturum", version)), (j, line) -> notes.add(line));
    }

    @AfterEach
    void defaults() {
        LoaderFlags.DISABLE_BACKPORT_COPIES.clear();
        BackportCopies.configure(new Properties());
    }

    @Test
    void theSystemPropertyWinsOverTheFile() {
        LoaderFlags.DISABLE_BACKPORT_COPIES.set("false");
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "true"));
        LoaderFlags.DISABLE_BACKPORT_COPIES.set("enableStones");
        assertEquals("etfuturum:enableStones", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
        LoaderFlags.DISABLE_BACKPORT_COPIES.clear();
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
    }

    @Test
    void aComparedVersionLosesItsCopiesAndTheReportSaysSo() {
        assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, "2.6.2", null));
        assertTrue(notes.get(0).contains("for good") && notes.get(0).contains("mods.disableBackportCopies = false"), notes.toString());
        assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, "2.6.2", "true"));
    }

    @Test
    void thePackKeepsAllOrSome() {
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
        assertTrue(notes.isEmpty());
        assertEquals("etfuturum:enableConcrete,enableStones", apply(LegacyVersion.V1_7_10, "2.6.2", "enableStones, enableConcrete"));
        assertTrue(notes.get(0).contains("kept on: enableConcrete, enableStones"), notes.toString());
    }

    @Test
    void anOlderVersionThanTheFirstComparedOneKeepsThemWithALine() {
        for (String version : new String[] {"2.6.1", "2.4.0-beta-1", "dev"}) {
            assertEquals("", apply(LegacyVersion.V1_7_10, version, null));
            assertTrue(notes.get(0).contains(version) && notes.get(0).contains("not been compared"), notes.toString());
        }
        assertEquals("", apply(LegacyVersion.V1_12_2, "2.6.2", null));
        assertTrue(notes.isEmpty(), "another Minecraft version's mod of that id");
    }

    @Test
    void laterVersionsLoseThemTooAndOneNobodyComparedSaysSo() {
        for (String version : new String[] {"2.6.2.25-GTNH", "2.7.12-GTNH"}) {
            assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, version, null));
            assertFalse(notes.get(0).contains("newer than"), notes.toString());
        }
        for (String version : new String[] {"2.7.13-GTNH", "2.10.0", "3.0"}) {
            assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, version, null));
            assertTrue(notes.get(0).contains(version + " is newer than"), notes.toString());
        }
    }

    /** A jar with the given files that declares the mod. */
    private static LegacyJar jar(java.nio.file.Path dir, String version, String... files) throws java.io.IOException {
        java.nio.file.Path path = dir.resolve("mod-" + files.length + ".jar");
        try (var zip = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(path))) {
            for (String f : files) zip.putNextEntry(new java.util.zip.ZipEntry(f));
        }
        LegacyJar jar = BackportModsTest.jar(LegacyVersion.V1_7_10, "etfuturum", version);
        jar.path = path;
        return jar;
    }

    @Test
    void aSwitchWithContentOfTheModsOwnStaysOnWhereThatContentIs(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws java.io.IOException {
        String woods = "ganymedes01/etfuturum/blocks/BlockStrippedLogCompat.class", mallet = "ganymedes01/etfuturum/items/ItemCoopersMallet.class";
        LegacyJar plain = jar(dir, "2.6.2"), full = jar(dir, "2.7.12-GTNH", woods, mallet);
        LegacyJar biomes = BackportModsTest.jar(LegacyVersion.V1_7_10, "BiomesOPlenty", "2.1.0"), newer = BackportModsTest.jar(LegacyVersion.V1_12_2, "biomesoplenty", "7.0.1");
        assertEquals("etfuturum", BackportCopies.apply(List.of(plain, biomes), (j, line) -> {}), "that version has none of its own");
        assertEquals("etfuturum:+enableBarrel", BackportCopies.apply(List.of(full), (j, line) -> {}));
        assertEquals("etfuturum:+enableBarrel", BackportCopies.apply(List.of(full, newer), (j, line) -> {}), "another Minecraft version's mod");
        List<String> on = List.of(BackportCopies.apply(List.of(biomes, full), (j, line) -> {}).substring("etfuturum:".length()).split(","));
        assertEquals(10, on.size());
        assertTrue(on.containsAll(List.of("+enableBarrel", "+enableNewBoats", "+enableStrippedLogs", "+enableVanillaDoors")), on.toString());
        Properties p = new Properties();
        p.setProperty(BackportCopies.KEY, "enableBarrel");
        BackportCopies.configure(p);
        assertEquals("etfuturum:enableBarrel", BackportCopies.apply(List.of(full), (j, line) -> {}), "the pack keeps the copy");
    }

    @Test
    void noModIsOnBothLists() {
        for (String id : BackportCopies.table().keySet()) assertFalse(BackportMods.table().containsKey(id), id);
    }
}
