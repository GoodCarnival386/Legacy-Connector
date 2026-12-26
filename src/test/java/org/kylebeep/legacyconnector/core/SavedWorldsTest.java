package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A mod's create-world screen may write its own file into the folder first: that is no world yet, and the game makes one from the settings. */
class SavedWorldsTest {
    @TempDir Path saves;

    @Test
    void aFolderIsAWorldWhenItHasLevelDat() throws Exception {
        Path world = Files.createDirectories(saves.resolve("New World/OwnSettings")).getParent();
        Files.writeString(world.resolve("OwnSettings/Config.yaml"), "a: 1");
        assertFalse(SavedWorlds.holdsWorld(saves, "New World"));
        assertFalse(SavedWorlds.holdsWorld(saves, "Nowhere"));
        Files.writeString(world.resolve("level.dat_old"), "");
        assertTrue(SavedWorlds.holdsWorld(saves, "New World"));
        Files.move(world.resolve("level.dat_old"), world.resolve("level.dat"));
        assertTrue(SavedWorlds.holdsWorld(saves, "New World"));
    }
}
