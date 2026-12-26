package org.kylebeep.legacyconnector.core;

import java.util.function.Supplier;

/**
 * The chunk the server is writing for its unload right now, for the hosted tile entity that is being written with it. Up to 1.12.2 a chunk was saved while it
 * was still one of the loaded ones; now it leaves them first. A tile entity that looks at its other half in its {@code writeToNBT} (a two block high display
 * stand) made the server read the same chunk from its file again, as it was before this save, and wait for that. It gets the chunk that is still there.
 *
 * <p>What it changes there is not lost: a chunk that was changed after its blocks were written is written once more before anything reaches the file or a
 * mod's saving event. Nobody else gets this answer, on no other thread, and not once the data is written: then the game loads the chunk as always.
 */
public final class UnloadingChunk {
    /** Writes a chunk gets when its own tile entities change it each time. */
    private static final int WRITES = 3;

    /** What the write has to know of a chunk. */
    public interface Marks {
        boolean unsaved();

        void unsaved(boolean unsaved);

        /** A copy of which tile entity is where. */
        Object tiles();
    }

    private static volatile Thread writer;
    private static Object level;
    private static long pos;
    private static Object chunk;
    private static boolean asking;
    private static boolean answered;

    private UnloadingChunk() {}

    /** The data of a chunk that is unloaded, with everything its hosted tile entities did to it meanwhile. */
    public static <T> T write(Object ofLevel, long at, Object unloading, Marks marks, Supplier<T> data) {
        Thread oldWriter = writer;
        if (oldWriter != null && oldWriter != Thread.currentThread()) return data.get();
        Object oldLevel = level, oldChunk = chunk;
        long oldPos = pos;
        boolean oldAsking = asking, oldAnswered = answered;
        level = ofLevel;
        pos = at;
        chunk = unloading;
        asking = false;
        writer = Thread.currentThread();
        try {
            for (int i = 1; ; i++) {
                answered = false;
                Object before = marks.tiles();
                T written = data.get();
                if (!answered || i == WRITES || !marks.unsaved() && before.equals(marks.tiles())) return written;
                marks.unsaved(false);
            }
        } finally {
            level = oldLevel;
            pos = oldPos;
            chunk = oldChunk;
            asking = oldAsking;
            answered = oldAnswered;
            writer = oldWriter;
        }
    }

    /** Whether this thread is writing a chunk that is unloaded: all that is asked in a running game. */
    public static boolean writing() {
        return writer != null && writer == Thread.currentThread();
    }

    /** Runs the write of one tile entity, or a wait of the server in which others get their turn ({@code hosted} false). */
    public static <T> T asking(boolean hosted, Supplier<T> what) {
        boolean old = asking;
        asking = hosted;
        try {
            return what.get();
        } finally {
            asking = old;
        }
    }

    /** The chunk at that place when a hosted tile entity asks for the one it is written with, else null. */
    public static Object at(Object ofLevel, long at) {
        if (!writing() || !asking || pos != at || level != ofLevel) return null;
        answered = true;
        return chunk;
    }
}
