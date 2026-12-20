package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Display list names, compiling and a list called while compiling another (DisplayLists1165); nothing here draws. */
class DisplayLists1165Test {
    private static Immediate1165.Batch batch() {
        return new Immediate1165.Batch(1, new float[Immediate1165.FLOATS * 2], 2, false, false, new float[] {1, 1, 1, 1}, false);
    }

    @Test
    void namesAreConsecutiveAndAListRecordsItsBatches() {
        assertEquals(0, DisplayLists1165.glGenLists(0), "GL answers 0 for an empty range");
        int first = DisplayLists1165.glGenLists(2);
        assertTrue(first > 0);
        assertTrue(DisplayLists1165.glIsList(first + 1));

        assertFalse(DisplayLists1165.record(batch()), "no list compiling: the batch is drawn");
        DisplayLists1165.glNewList(first, DisplayLists1165.GL_COMPILE);
        assertTrue(DisplayLists1165.compiling());
        assertTrue(DisplayLists1165.record(batch()), "GL_COMPILE: recorded, not drawn");
        DisplayLists1165.glEndList();
        assertFalse(DisplayLists1165.compiling());

        // a list called while compiling another becomes part of it (GL_COMPILE: nothing drawn now)
        DisplayLists1165.glNewList(first + 1, DisplayLists1165.GL_COMPILE);
        DisplayLists1165.glCallList(first);
        assertTrue(DisplayLists1165.record(batch()));
        DisplayLists1165.glEndList();

        DisplayLists1165.glNewList(first, DisplayLists1165.GL_COMPILE_AND_EXECUTE);
        assertFalse(DisplayLists1165.record(batch()), "GL_COMPILE_AND_EXECUTE: recorded and drawn");
        DisplayLists1165.glEndList();

        DisplayLists1165.glDeleteLists(first, 2);
        assertFalse(DisplayLists1165.glIsList(first));
        assertFalse(DisplayLists1165.glIsList(first + 1));
    }
}
