package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class ChunkViewsTest {
    @Test
    void keepsAViewForTheVeryChunkItWasMadeFor() {
        var views = new ChunkViews<Object>();
        Object chunk = new Object(), beside = new Object(), view = new Object(), viewBeside = new Object();
        assertNull(views.get(chunk, 3, -5));
        views.put(chunk, 3, -5, view);
        views.put(beside, 4, -5, viewBeside);
        assertSame(view, views.get(chunk, 3, -5));
        assertSame(viewBeside, views.get(beside, 4, -5));
        assertNull(views.get(new Object(), 3, -5), "the same place loaded again");
        assertNull(views.get(new Object(), 19, 11), "another place of the same slot");
    }

    @Test
    void theLaterChunkOfASlotTakesIt() {
        var views = new ChunkViews<Object>();
        Object first = new Object(), second = new Object(), a = new Object(), b = new Object();
        views.put(first, 0, 0, a);
        views.put(second, 16, 16, b);
        assertNull(views.get(first, 0, 0));
        assertSame(b, views.get(second, 16, 16));
    }
}
