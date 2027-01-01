package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A Forge mod whose Minecraft range names 1.20.0 and not 1.20.1 is read as a 1.20.1 mod; a range of 1.20.2 and later names its release. */
class Minecraft120RangeTest {
    private static LegacyJar inspect(Path dir, String range) throws Exception {
        Path jar = dir.resolve("r.jar");
        String toml = """
                modLoader="javafml"
                loaderVersion="[46,)"
                license="MIT"
                [[mods]]
                modId="ranged"
                version="1"
                [[dependencies.ranged]]
                modId="minecraft"
                mandatory=true
                versionRange="%s"
                """.formatted(range);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            z.write(toml.getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        return LegacyJarInspector.inspect(jar);
    }

    @Test
    void oneTwentyZeroAloneIsTaken(@TempDir Path dir) throws Exception {
        for (String range : new String[] {"[1.20]", "[1.20,1.20.1)", "[1.20,1.20]"}) {
            LegacyJar jar = inspect(dir, range);
            assertNotNull(jar, range);
            assertEquals(LegacyVersion.V1_20_1, jar.version, range);
        }
    }

    @Test
    void laterReleasesHaveTheirOwnStage(@TempDir Path dir) throws Exception {
        String[][] cases = {{"[1.20.2]", "1.20.2"}, {"[1.20.2,1.21)", "1.20.2"}, {"[1.20.4]", "1.20.4"}, {"[1.20.3,1.20.4]", "1.20.3"}, {"[1.20.6,)", "1.20.6"}, {"1.20.4", "1.20.4"}};
        for (String[] c : cases) {
            LegacyJar jar = inspect(dir, c[0]);
            assertNotNull(jar, c[0]);
            assertEquals(c[1], jar.release, c[0]);
            assertEquals(c[1], jar.madeFor(), c[0]);
            assertEquals(LegacyVersion.V1_20_1, jar.version, c[0]);
            assertNull(jar.sourceVersion, c[0]);
        }
        for (String range : new String[] {"[1.20,1.21)", "[1.20.1,)"}) assertNull(inspect(dir, range).release, range);
        for (String range : new String[] {"[1.21.1]", "[1.21,)"}) assertNull(inspect(dir, range), range);
    }
}
