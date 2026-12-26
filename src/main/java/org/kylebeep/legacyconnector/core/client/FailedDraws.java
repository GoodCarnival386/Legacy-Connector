package org.kylebeep.legacyconnector.core.client;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Places whose old block renderer threw while their chunk section was meshed. The old game ended there; here the block shows its generated model,
 * and nothing would draw it again until a block beside it changes. So the place is drawn again after a while, a few times at growing distances: a
 * failure that passes leaves no lasting stand-in, and a renderer that always throws is not called for ever. {@link #failed} and {@link #drawn}
 * are called by the meshing threads, {@link #tick} by the client thread.
 */
public final class FailedDraws {
    /** Client ticks from a failure to the next drawing, by the number of drawings asked for before it. */
    private static final int[] WAITS = {2, 10, 40, 200};
    /** A world full of failing blocks is a broken renderer, not a passing failure: further places are not followed. */
    private static final int MOST = 4096;

    /** Asks for the place to be meshed again (client thread). */
    public interface Redraw {
        void at(long place);
    }

    /** {@code asked}: drawings asked for so far; {@code due}: the tick of the next one, or -1 while none is planned. */
    private record Entry(int asked, long due) {}

    private final ConcurrentHashMap<Long, Entry> places = new ConcurrentHashMap<>();
    private final Redraw redraw;
    private volatile long now;

    public FailedDraws(Redraw redraw) {
        this.redraw = redraw;
    }

    /** The renderer threw at the place; true when a drawing asked for here failed too: the failure did not pass. */
    public boolean failed(long place) {
        if (places.size() >= MOST && !places.containsKey(place)) return true;
        Entry e = places.compute(place, (k, old) -> {
            if (old == null) return new Entry(0, now + WAITS[0]);
            if (old.due >= 0 || old.asked >= WAITS.length) return old; // one is planned already, or enough were asked for
            return new Entry(old.asked, now + WAITS[old.asked]);
        });
        return e.asked > 0;
    }

    /** The renderer drew the place. */
    public void drawn(long place) {
        if (!places.isEmpty()) places.remove(place);
    }

    /** Whether the place still shows its stand-in. */
    public boolean waiting(long place) {
        return places.containsKey(place);
    }

    /** Once a client tick. */
    public void tick() {
        long time = ++now;
        if (places.isEmpty()) return;
        List<Long> due = new ArrayList<>();
        for (var place : places.entrySet()) {
            Entry e = place.getValue();
            // the count goes up before the drawing: a meshing thread may be done with it before this method is
            if (e.due >= 0 && e.due <= time && places.replace(place.getKey(), e, new Entry(e.asked + 1, -1))) due.add(place.getKey());
        }
        for (long place : due) redraw.at(place);
    }

    public void clear() {
        places.clear();
    }
}
