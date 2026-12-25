package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileFilter;
import java.io.FilenameFilter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModsFolderTest {
    @TempDir Path game;

    private static List<String> names(File[] files) {
        return Arrays.stream(files).map(File::getName).sorted().toList();
    }

    private File mods() throws Exception {
        for (String f : new String[] {"mods/native.jar", "mods/both.jar", "mods/1.4.7/both.jar", "mods/1.4.7/extrabees.jar", "mods/1.4.7/readme.txt", "mods/1.12.2/other.jar"}) {
            Path p = game.resolve(f);
            Files.createDirectories(p.getParent());
            Files.writeString(p, "");
        }
        return game.resolve("mods").toFile();
    }

    @Test
    void theJarsOfTheAskersVersionStandInTheList() throws Exception {
        File mods = mods();
        assertEquals(List.of("1.12.2", "1.4.7", "both.jar", "extrabees.jar", "native.jar"), names(ModsFolder.listFiles(mods, "1.4.7")));
        assertEquals(List.of("extrabees.jar"), names(ModsFolder.listFiles(mods, (FilenameFilter) (d, n) -> n.startsWith("extra"), "1.4.7")));
        assertEquals(List.of("both.jar", "extrabees.jar", "native.jar"), names(ModsFolder.listFiles(mods, (FileFilter) File::isFile, "1.4.7")));
        for (String name : ModsFolder.list(mods, "1.4.7")) assertTrue(new File(mods, name).exists(), name);
        assertEquals(5, ModsFolder.list(mods, "1.4.7").length);
    }

    @Test
    void otherFoldersAreListedAsTheyAre() throws Exception {
        File mods = mods();
        assertArrayEquals(mods.listFiles(), ModsFolder.listFiles(mods, "1.6.4"));
        assertArrayEquals(game.toFile().listFiles(), ModsFolder.listFiles(game.toFile(), "1.4.7"));
        assertNull(ModsFolder.listFiles(game.resolve("none").toFile(), "1.4.7"));
        assertNull(ModsFolder.list(game.resolve("none").toFile(), "1.4.7"));
    }
}
