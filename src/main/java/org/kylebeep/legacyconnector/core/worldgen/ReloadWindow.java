package org.kylebeep.legacyconnector.core.worldgen;

/**
 * The server ticks in which a mod reads back what it saved by position: the first ones after the server started, and the one after a player logged in
 * or a world was loaded (ChickenChunks revives a player's loaders in the world tick after the login when loading for absent players is off). The old
 * game loaded the chunk for such a read. In every other tick a read of an unloaded chunk answers "nothing there".
 */
public final class ReloadWindow {
    static final int STARTING_TICKS = 20;

    private int event = -1;

    /** A login or a world load happened while the server had counted {@code tick} ticks. */
    public void mark(int tick) {
        event = tick;
    }

    public boolean open(int tick) {
        // the count starts again with the next server of the same game: a mark ahead of it is an older server's
        return tick <= STARTING_TICKS || event >= 0 && tick >= event && tick - event <= 1;
    }
}
