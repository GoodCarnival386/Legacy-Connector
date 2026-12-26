package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** Methods of 1.20.1's jukebox that 1.21.1's song player took over, put back for mods' hooks; the layer calls them when the player starts or stops. */
public interface LegacyJukebox {
    /** 1.20.1's {@code startPlaying()}, called when a disc started. */
    void lc$startPlaying();

    /** 1.20.1's {@code stopPlaying()}, called when a disc stopped (taken out, or at its end). */
    void lc$stopPlaying();

    /** The old tick's own {@code stopPlaying()} call: the disc came to its end. */
    void lc$songFinished();
}
