package org.kylebeep.legacyconnector.core.client;

/**
 * Whether an old window handed a mouse button on to the game's own container window. Up to 1.12.2 that class did the slot clicks, so a window that
 * kept a press for itself (a tab beside the window, a panel over the slots) clicked no slot and threw no carried stack. The hosting screen does
 * the slot clicks now, and asks here whether the original would have.
 */
public final class WindowClicks {
    private boolean reached;
    private boolean kept;

    /** The game's own handling was called: by the window's super call, or because it overrides nothing. */
    public void reached() {
        reached = true;
    }

    /** Before the window is given a press or a release. */
    public void begin() {
        reached = false;
    }

    /** After the press: true when the hosting screen clicks. {@code hostOwned}: the window sent a click the host does in its place. */
    public boolean pressed(boolean hostOwned) {
        kept = !reached && !hostOwned;
        return !kept;
    }

    /** Whether the window kept the last press: what it sends until the release is its own. */
    public boolean kept() {
        return kept;
    }

    /** After the release: true when the hosting screen handles it. A release the window kept after a press it passed on still ends the host's drag. */
    public boolean released() {
        boolean host = !kept || reached;
        kept = false;
        return host;
    }
}
