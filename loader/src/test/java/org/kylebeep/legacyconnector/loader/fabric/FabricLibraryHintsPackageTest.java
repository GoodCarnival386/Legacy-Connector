package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A library a mod uses without naming it is said to the player by its name, under the package of its older releases too. */
class FabricLibraryHintsPackageTest {
    @Test
    void namesTheShieldLibraryByItsOlderPackage(@TempDir Path dir) throws Exception {
        Path jar = dir.resolve("shields.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry("a/Shield.class"));
            out.write("com/github/crimsondawn45/fabricshieldlib/lib/object/FabricBannerShieldItem".getBytes(StandardCharsets.US_ASCII));
        }
        var found = FabricLibraryHints.uses(jar, null);
        assertTrue(FabricLibraryHints.PACKAGES.stream().anyMatch(l -> l.name().equals("Fabric Shield Lib") && found.contains(l.prefix())), found.toString());
    }
}
