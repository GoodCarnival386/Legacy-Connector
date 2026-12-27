package org.kylebeep.legacyconnector.client;

/**
 * When {@link WorldLastDepth} copies the depth buffer. That is a full-screen copy, and most handlers draw something only now and then (a held item's
 * outline, a beam), so a frame in which none of them draws has no copy at all: the depth is kept for the handlers only while one of them has drawn
 * lately, and put in place at the first thing one of them draws. The first frame of a drawing after a pause is drawn against the real depth.
 */
final class DepthStandIn {
    /** Frames without a drawing after which the depth is no longer kept. */
    static final int KEEP = 100;

    interface Copies {
        /** Keeps the depth as it is now, for the handlers; false when it cannot. */
        boolean keep();

        /** Whether the game's own picture is drawn into or read, and not only a target of the mod's. */
        boolean onScreen();

        /** Puts the kept depth in place of the real one; false when it cannot. */
        boolean putIn();

        /** Puts the real one back. */
        void putBack();
    }

    private final Copies copies;
    private int quiet = KEEP;
    private boolean kept, waiting, in;

    DepthStandIn(Copies copies) {
        this.copies = copies;
    }

    /** A new frame, right before its translucent layer. A handler that has drawn and then renders the level again keeps the depth in place. */
    void frame(boolean possible) {
        if (in) return; // the kept depth is the one in use: it would be copied onto itself
        if (quiet < KEEP) quiet++;
        kept = possible && quiet < KEEP && copies.keep();
    }

    /** A handler, or the end of the pass that draws what one left batched, is about to draw. */
    void drawing() {
        if (!waiting) return;
        if (!copies.onScreen()) return; // a map in a target of the mod's: asked again at its next draw
        quiet = 0;
        waiting = false;
        in = kept && copies.putIn();
    }

    /** Runs handlers, then {@code finish}, which draws what they left batched. One of them may render the level again, and its handlers run inside. */
    void draw(Runnable handlers, Runnable finish) {
        boolean outerWaiting = waiting, outerIn = in;
        waiting = !outerIn; // already in place: it stays there for the outer handlers, which put the real one back
        try {
            handlers.run();
        } finally {
            try {
                finish.run();
            } finally {
                try {
                    if (in && !outerIn) copies.putBack();
                } finally {
                    waiting = outerWaiting;
                    in = outerIn;
                }
            }
        }
    }
}
