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
     * a glint over a copy came through in stripes. While one pass of a mesh cannot be kept and one writes depth, all its passes are written out, so they agree,
     * whichever comes first. The passes may come from several lists or buffers with the same corners: they are drawn under the very same pose in one frame.
     *
     * <p>Not noticed: a pass drawn without a list or a buffer object, and a list that cannot be copied at all.
     */
    static final class Layers {
        /** Frames without such a pass after which copies are used again. */
        static final int REMEMBERED_FRAMES = 200;
        private static final long NEVER = Long.MIN_VALUE / 2;

        /** What was drawn under one pose in the frame. */
        private static final class Pose {
            long frame = NEVER;
            int key;
            boolean over, solid;
            final List<Layers> meshes = new ArrayList<>();
        }

        /** By the last bits of the pose; the later of two poses that share them is remembered. */
        private static final Pose[] POSES = new Pose[256];
        private static long lastPass = NEVER;
        /** Draws written out for this reason, for the log. */
        static long writtenOut;
        /** The last frame with a pass that cannot be kept, and with one that writes depth. */
        private long over = NEVER, solid = NEVER;

        /** Whether such passes were drawn lately by any mesh; without them nothing is remembered about the others. */
        static boolean watching(long frame) {
            return frame - lastPass <= REMEMBERED_FRAMES;
        }

        /**
         * A pass held against the depth is drawn; {@code cannot}: no copy can draw it. Whether it is to be written out although it could be kept.
         */
        boolean pass(long frame, boolean cannot, boolean writesDepth, IntSupplier pose) {
            if (cannot) over = lastPass = frame;
            if (writesDepth) solid = frame;
            if (watching(frame)) underPose(frame, cannot, writesDepth, pose.getAsInt());
            if (cannot || frame - over > REMEMBERED_FRAMES || frame - solid > REMEMBERED_FRAMES) return false;
            writtenOut++;
            return true;
        }

        private void underPose(long frame, boolean cannot, boolean writesDepth, int key) {
            int slot = (key ^ key >>> 16 ^ key >>> 8) & POSES.length - 1;
            Pose p = POSES[slot];
            if (p == null) p = POSES[slot] = new Pose();
            if (p.frame != frame || p.key != key) {
                p.frame = frame;
                p.key = key;
                p.over = p.solid = false;
                p.meshes.clear();
            }
            if (cannot && !p.over) {
                p.over = true;
                for (Layers mesh : p.meshes) mesh.over = frame;
            }
            if (writesDepth && !p.solid) {
                p.solid = true;
                for (Layers mesh : p.meshes) mesh.solid = frame;
            }
            if (p.over) over = frame;
            if (p.solid) solid = frame;
            if (!(p.over && p.solid)) p.meshes.add(this); // later draws find both marks by themselves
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
