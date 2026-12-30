package org.kylebeep.legacyconnector.v1_13_2.migrate;

import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilder1165;

/**
 * 1.13's {@code ISurfaceBuilder} was an interface: {@code buildSurface(...)}, which every builder wrote itself, and {@code setSeed(long)}, empty by
 * default. 1.14 made it a class made with the reader of its configuration. A mod's own builder extends this one instead
 * (forward/1.13.2/mc-uninterfaces.txt); both methods have the later class's names and shapes by then.
 */
public abstract class SurfaceBuilder1132 extends SurfaceBuilder1165 {
    protected SurfaceBuilder1132() {
        super((com.mojang.serialization.Codec<?>) null);
    }
}
