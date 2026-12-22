package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The version of a data pack wrapped in a jar. */
class DataPackJarsTest {
    @TempDir
    Path dir;

    private LegacyVersion version(String meta, String... files) throws IOException {
        Path p = Files.createTempFile(dir, "pack", ".jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            z.putNextEntry(new ZipEntry("pack.mcmeta"));
            z.write(meta.getBytes(StandardCharsets.UTF_8));
            for (String f : files) {
                z.putNextEntry(new ZipEntry(f));
                z.write("{}".getBytes(StandardCharsets.UTF_8));
            }
        }
        try (ZipFile zip = new ZipFile(p.toFile())) {
            return DataPackJars.version(zip);
        }
    }

    @Test
    void thePackFormatNamesTheVersion() throws IOException {
        String biome = "data/minecraft/worldgen/biome/ocean.json";
        assertEquals(LegacyVersion.V1_17_1, version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", biome));
        assertEquals(LegacyVersion.V1_16_5, version("{\"pack\": {\"pack_format\": 6, \"description\": \"\"}}", biome));
        assertNull(version("{\"pack\": {\"pack_format\": 15, \"description\": \"\"}}", biome));
        assertNull(version("{\"pack\": {\"pack_format\": 7, \"supported_formats\": [7, 48], \"description\": \"\"}}", biome), "several versions");
        assertNull(version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", biome, "data/m/worldgen/placed_feature/x.json"), "a number left behind");
        assertNull(version("{\"pack\": {\"pack_format\": 7, \"description\": \"\"}}", "assets/m/lang/en_us.json"), "no data");
        assertNull(version("not json", biome));
    }
}
