package org.kylepitcock.legacyconnector.v1_18_2.world;

import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;

/** Server-level shapes of 1.18 that 1.19 folded into a level stem. */
public final class Levels1182 {
    private Levels1182() {}

    /**
     * 1.18's {@code new ServerLevel(..., Holder<DimensionType> type, listener, ChunkGenerator generator, ...)}: the level stem 1.19 and later take,
     * made of the same type and generator.
     */
    public static LevelStem levelStem(Holder<DimensionType> type, ChunkGenerator generator) {
        return new LevelStem(type, generator);
    }
}
