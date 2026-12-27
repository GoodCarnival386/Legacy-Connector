package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The order of the packets a click of the player sends. Up to 1.18.2 {@code MultiPlayerGameMode} ({@code PlayerControllerMP}) sent its own packet first and
 * only then used the item, broke the block or told the block of the hit: read in the bytecode of 1.7.10, 1.12.2, 1.14.4, 1.16.5 and 1.18.2. Since 1.19 the
 * click runs inside a prediction and the game's packet goes out after it. A packet an old mod sent from its item or block then came to the server before the
 * block it is about was placed (or dug). So what those mods send while the click runs waits until the game's packet is out, in the order they sent it.
 *
 * <p>What came before the packet in those versions still goes at once: {@code onItemUseFirst}, the clicked block's own activation and 1.7.10's
 * {@code PlayerInteractEvent} ({@link #before}). Mods of 1.19 and later met today's order. A mod's packet leaves through {@link #later}.</p>
 */
public final class AfterClick {
    private static final class Click {
        int depth;
        boolean holding, unsent;
        final List<Runnable> held = new ArrayList<>();
    }

    /** Only the client thread clicks; the integrated server's thread has none of its own. */
    private static final ThreadLocal<Click> CLICK = new ThreadLocal<>();

    private AfterClick() {}

    /** Runs a click of the player with the game's own packet at its end; {@code holding}: all of it came after that packet. */
    public static void click(boolean holding, Runnable click) {
        Click outer = CLICK.get(), c = outer == null ? new Click() : outer;
        boolean before = c.holding;
        if (outer == null) CLICK.set(c);
        c.depth++;
        c.holding = before || holding;
        try {
            click.run();
        } finally {
            c.holding = before;
            if (--c.depth == 0) {
                CLICK.remove();
                for (Runnable packet : c.held) packet.run();
            }
        }
    }

    /** Runs the part of a click that came after the game's packet. */
    public static <T> T after(Supplier<T> part) {
        return with(true, part);
    }

    /** Runs a part of a click that came before the game's packet. */
    public static <T> T before(Supplier<T> part) {
        return with(false, part);
    }

    private static <T> T with(boolean holding, Supplier<T> part) {
        Click c = CLICK.get();
        if (c == null) return part.get();
        boolean outer = c.holding;
        c.holding = holding;
        try {
            return part.get();
        } finally {
            c.holding = outer;
        }
    }

    /** Whether the packet an old mod sends now waits for the game's own; if not, the caller sends it at once. */
    public static boolean later(Runnable send) {
        Click c = CLICK.get();
        if (c == null || !c.holding) return false;
        c.held.add(send);
        return true;
    }

    /** The game sends no packet for this click: 1.7.10's client returned from {@code onPlayerRightClick} when {@code onItemUseFirst} was true. */
    public static void unsent() {
        Click c = CLICK.get();
        if (c != null) c.unsent = true;
    }

    /** Whether the game's packet of this click stays unsent; asked where it is sent. */
    public static boolean takeUnsent() {
        Click c = CLICK.get();
        if (c == null || !c.unsent) return false;
        c.unsent = false;
        return true;
    }

    /** Whether the game's own packet came first in a mod's version ("1.16.5"; the empty string is 1.20.1): 1.13 to 1.18.2 of the in-place hosted ones. */
    public static boolean packetFirst(String sourceVersion) {
        String[] v = sourceVersion == null ? new String[0] : sourceVersion.split("[^0-9]+");
        if (v.length < 2 || !v[0].equals("1") || v[1].isEmpty()) return false;
        int minor = Integer.parseInt(v[1]);
        return minor >= 13 && minor <= 18;
    }
}
