package legacyconnector.v1_7_10.net.minecraft.client.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

/** A mod that reads a model through its jar's resource pack gets it as the mod wrote it, not the copy converted for the game. */
class KeptOriginals1710Test {
    @Test
    void thePackOfAJarServesTheKeptOriginal() throws Exception {
        File jar = File.createTempFile("pack", ".jar");
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(jar.toPath()))) {
                put(zip, "assets/m/models/block/a.json", "converted");
                put(zip, "legacyconnector_raw/assets/m/models/block/a.json", "original");
                put(zip, "assets/m/models/block/b.json", "unchanged");
                put(zip, "legacyconnector_raw/assets/m/models/data.json", "no model");
            }
            var pack = new FileResourcePack(jar);
            try {
                assertEquals("original", read(pack, "assets/m/models/block/a.json"));
                assertEquals("unchanged", read(pack, "assets/m/models/block/b.json"));
                assertTrue(pack.hasResourceName("assets/m/models/data.json"));
                assertEquals("no model", read(pack, "assets/m/models/data.json"));
                assertFalse(pack.hasResourceName("assets/m/models/none.json"));
            } finally {
                pack.close();
            }
        } finally {
            jar.delete();
        }
    }

    private static String read(FileResourcePack pack, String name) throws Exception {
        try (var in = pack.getInputStreamByName(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void put(ZipOutputStream zip, String name, String text) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
