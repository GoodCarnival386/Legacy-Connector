package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The colours of FML's loading screen come from its file, and the file gets those it lacks. */
class SplashColours1122Test {
    private static Object field(String name) throws Exception {
        var field = SplashProgress.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(null);
    }

    @Test
    void theFileIsReadAndCompleted(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("config").resolve("splash.properties");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "background=0x203048\nrotate=true\n");
        try {
            SplashProgress.mcc$read(file);
            assertEquals(0x203048, field("backgroundColor"));
            assertEquals(true, field("rotate"));
            assertEquals(0xCB3D35, field("barColor"));
            assertEquals(false, field("enabled"));
            var saved = new java.util.Properties();
            try (var in = Files.newBufferedReader(file)) {
                saved.load(in);
            }
            assertEquals("0x203048", saved.getProperty("background"));
            assertEquals("0xCB3D35", saved.getProperty("bar"));
            assertEquals("true", saved.getProperty("enabled"));
            assertEquals(15, saved.size());
        } finally {
            SplashProgress.mcc$read(dir.resolve("other").resolve("splash.properties"));
        }
        assertEquals(0xFFFFFF, field("backgroundColor"));
        assertTrue(Files.exists(dir.resolve("other").resolve("splash.properties")));
    }
}
