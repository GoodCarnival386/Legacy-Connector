package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Random;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkSource;

/** Forge 25's {@code IWorldGenerator}: Forge kept the type of 1.12 but nothing asked for one any more, so mods only implement it. */
public interface WorldGenerator1132 {
    void generate(Random random, int chunkX, int chunkZ, Level level, ChunkGenerator generator, ChunkSource chunks);
}
