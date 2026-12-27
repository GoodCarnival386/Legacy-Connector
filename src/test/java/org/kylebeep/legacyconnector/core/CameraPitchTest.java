package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The tilt of the view old mods read as {@code cameraPitch}: a step per tick, whenever it is asked for. */
class CameraPitchTest {
    /** Falling with 0.5 blocks a tick the view tends to atan(0.1) * 15. */
    private static final double TARGET = Math.atan(0.1D) * 15.0D;

    @Test
    void itFollowsTheFallAStepPerTick() {
        var pitch = new CameraPitch();
        pitch.at(100, -0.5D, false);
        assertEquals(0.0F, pitch.now());
        pitch.at(101, -0.5D, false);
        assertEquals(TARGET * 0.8D, pitch.now(), 1e-5);
        assertEquals(0.0F, pitch.before());
        pitch.at(101, -0.5D, false); // the second question of a tick changes nothing
        assertEquals(TARGET * 0.8D, pitch.now(), 1e-5);
        pitch.at(102, -0.5D, false);
        assertEquals(TARGET * 0.96D, pitch.now(), 1e-5);
        assertEquals(TARGET * 0.8D, pitch.before(), 1e-5);
    }

    @Test
    void climbingTiltsTheOtherWayAndTheGroundLevelsIt() {
        var pitch = new CameraPitch();
        pitch.at(0, 0.5D, false);
        pitch.at(1, 0.5D, false);
        assertEquals(-TARGET * 0.8D, pitch.now(), 1e-5);
        pitch.at(2, 0.5D, true);
        assertEquals(-TARGET * 0.16D, pitch.now(), 1e-5);
        pitch.at(2000, 0.5D, true); // long not asked
        assertEquals(0.0D, pitch.now(), 1e-5);
    }

    @Test
    void whatAModWritesIsWhereItGoesOn() {
        var pitch = new CameraPitch();
        pitch.at(5, 0.0D, true);
        pitch.now(10.0F);
        pitch.before(4.0F);
        assertEquals(10.0F, pitch.now());
        assertEquals(4.0F, pitch.before());
        pitch.at(6, 0.0D, true);
        assertEquals(2.0F, pitch.now(), 1e-5);
        assertEquals(10.0F, pitch.before());
        pitch.at(1, 0.0D, true); // a new life counts its ticks from the start
        assertEquals(2.0F, pitch.now(), 1e-5);
    }
}
