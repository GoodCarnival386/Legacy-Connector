package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * A draw a mod keeps in a vertex buffer object and repeats every frame, on the GPU like the lists of {@link BakedLists}. A mod draws one buffer under
 * several states in a frame (The Betweenlands' mirror world: for the stencil, then in colour), so there is a copy per state. GL drew a buffer's quads in
 * their order and never sorted them, so the copies are not sorted either.
 */
public final class KeptDraw {
    /**
     * Copies kept at once; the one not drawn for the longest time goes when a further state comes. The light is part of the state: under the open sky or
     * in a tunnel there are sixteen levels of it, and with fewer copies than a frame needs each would be made again every frame.
     */
    static final int MAX_COPIES = 32;
    /** Copies made before the draw may be given up, and the draws each of them has to be good for. */
    static final int MIN_BAKES = 6, DRAWS_PER_BAKE = 6;
    /**
     * Draws after which both counts are halved: what was good for a long time must not pay for a copy in every frame later on (stars drawn alike all night
     * fade in the morning, each frame with another colour).
     */
    static final int REMEMBERED = 360;
    /** Draws of data that stays the same after which a draw given up while its data changed all the time gets another chance. */
    static final int RETRY = 120;
    /** Draws after which copies given up because every draw came under another state are tried again (fog that settles once the player stands still). */
    static final int RETRY_STATE = 1200;

    private static long frame;

    /** The number of the frame being drawn. */
    public static long frame() {
        return frame;
    }

    static void nextFrame() {
        frame++;
    }

    /**
     * The passes a mod draws over one another from the same corners. A copy's corners are turned by the graphics card, those of a draw that cannot be kept (a
     * glint with a texture matrix, texture coordinates from the position, a mod's own shader program) before they get there, and the two differ in the last bits:
     * a glint over a copy came through in stripes. While a mesh has such a pass and writes depth itself, all its passes are written out, so they agree. The pass
     * may come from another list or buffer with the same corners: it is then drawn under the very same pose in the same frame.
     */
    static final class Layers {
        /** Frames without such a pass after which copies are used again. */
        static final int REMEMBERED_FRAMES = 200;
        /** Draws that wrote depth last, looked through for the one under a pass. */
        private static final int RECENT = 64;
        private static final Layers[] MESHES = new Layers[RECENT];
        private static final int[] POSES = new int[RECENT];
        private static final long[] FRAMES = new long[RECENT];
        private static int next;
        private static long lastPass = Long.MIN_VALUE / 2;
        /** Draws written out for this reason, for the log. */
        static long writtenOut;
        private long over = Long.MIN_VALUE / 2, solid = Long.MIN_VALUE / 2;

        /** Whether such passes were drawn lately by any mesh; without them nothing is remembered about the others. */
        static boolean watching(long frame) {
            return frame - lastPass <= REMEMBERED_FRAMES;
        }

        /** A pass that cannot be kept was drawn against the depth, under {@code pose}. */
        void over(long frame, int pose) {
            over = lastPass = frame;
            for (int i = 0; i < RECENT; i++) {
                if (MESHES[i] != null && FRAMES[i] == frame && POSES[i] == pose) MESHES[i].over = frame;
            }
        }

        /** Whether a draw that could be kept is to be written out; {@code writesDepth}: other passes are held against it. */
        boolean writeOut(long frame, boolean writesDepth, IntSupplier pose) {
            if (writesDepth) {
                solid = frame;
                if (watching(frame)) {
                    MESHES[next] = this;
                    POSES[next] = pose.getAsInt();
                    FRAMES[next] = frame;
                    next = (next + 1) % RECENT;
                }
            }
            if (frame - over > REMEMBERED_FRAMES || frame - solid > REMEMBERED_FRAMES) return false;
            writtenOut++;
            return true;
        }
    }

    /** Makes and draws the copies; {@link BakedLists} in the game. */
    interface Copies<K, C> {
        boolean matches(C copy, K state);

        /** The copy for the state, or null when the draw cannot be kept. */
        C make(K state);

        void release(C copy);
    }

    /** Which copy a draw under a state uses. */
    static final class Store<K, C> {
        private final Copies<K, C> copies;
        private final int minBakes;
        private final List<C> kept = new ArrayList<>();
        private int draws, bakes;
        /** The draws of the data as it is now. */
        private int sinceChange;
        private boolean off, changed;
        /** Given up because of the states, not because a copy cannot be made; and the draws since. */
        private boolean states;
        private int sinceOff;
        /** The passes over the same corners; other calls and lists may share it. */
        Layers layers = new Layers();

        Store(Copies<K, C> copies) {
            this(copies, MIN_BAKES);
        }

        /** {@code minBakes}: copies made before they may be given up, at least as many as the states of one frame. */
        Store(Copies<K, C> copies, int minBakes) {
            this.copies = copies;
            this.minBakes = minBakes;
        }

        /** The copy for this draw, or null when it has to be written out: the first draw of the data, and once copies turn out useless. */
        C get(K state) {
            sinceChange++;
            if (off) {
                sinceOff++;
                if (!(changed && sinceChange >= RETRY || states && sinceOff >= RETRY_STATE)) return null;
                off = changed = false;
                draws = bakes = 0;
            }
            if (++draws >= REMEMBERED) {
                draws /= 2;
                bakes /= 2;
            }
            for (int i = kept.size() - 1; i >= 0; i--) {
                C c = kept.get(i);
                if (!copies.matches(c, state)) continue;
                if (i < kept.size() - 1) kept.add(kept.remove(i));
                return c;
            }
            if (sinceChange < 2) return null;
            if (bakes >= minBakes && bakes * DRAWS_PER_BAKE > draws) {
                giveUp(true);
                return null;
            }
            if (kept.size() >= MAX_COPIES) copies.release(kept.remove(0));
            bakes++;
            C made = copies.make(state);
            if (made == null) giveUp(false);
            else kept.add(made);
            return made;
        }

        private void giveUp(boolean states) {
            off = true;
            changed = false;
            this.states = states;
            sinceOff = 0;
            release();
        }

        /** The data is another: its copies go, what they cost so far still counts (a buffer filled anew every frame must not be copied every frame). */
        void change() {
            release();
            sinceChange = 0;
            changed = true;
        }

        void release() {
            for (C c : kept) copies.release(c);
            kept.clear();
        }
    }

    private LegacyVertices.Snapshot draw;
    private final Store<RenderContext.BakeState, DisplayLists.Entry> store =
            new Store<>(BakedLists.keeping(new Runnable[] {() -> LegacyVertices.emit(draw)}, true));

    private final Store<RenderContext.SlotState, DisplayLists.Entry> slotStore =
            new Store<>(BakedLists.inSlots(new Runnable[] {() -> LegacyVertices.emit(draw)}));

    /** Draws {@code data} from its copy for the current state; false when nothing was drawn and the caller has to write it out. */
    public boolean draw(LegacyVertices.Snapshot data) {
        if (data != draw) {
            if (draw != null) {
                store.change();
                slotStore.change();
            }
            draw = data;
        }
        return BakedLists.drawKept(store) || BakedLists.drawInSlot(slotStore);
    }

    /** The data is no longer needed: it changes, or the buffer is gone. */
    public void release() {
        store.change();
        slotStore.change();
        draw = null;
    }
}
