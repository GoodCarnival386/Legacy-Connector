package org.kylebeep.legacyconnector.core;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Which folders of the saves folder hold a world. */
public final class SavedWorlds {
    private SavedWorlds() {}

    /**
     * Whether the folder holds a world, as {@code SaveHandler.loadWorldInfo} of 1.7.10 and 1.12.2 decides it: level.dat or level.dat_old. The game's
     * {@code levelExists} takes any folder, and a mod's own screen may put its settings there before the world is made.
     */
    public static boolean holdsWorld(Path saves, String folder) {
        try {
            Path world = saves.resolve(folder);
            return Files.isRegularFile(world.resolve("level.dat")) || Files.isRegularFile(world.resolve("level.dat_old"));
        } catch (InvalidPathException e) {
            return false;
        }
    }
}
