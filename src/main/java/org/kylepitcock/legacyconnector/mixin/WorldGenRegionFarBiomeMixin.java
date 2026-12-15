package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A biome read through the world generation region for a chunk outside it. 1.20.1's feature step could read chunks up to 8 away, and features that spread
 * over several chunks (a cave style, a root system) ask the biome at their far sources; 1.21.1's feature step sees only the chunks next to it, and the
 * region throws "Requested chunk unavailable during world generation" for the rest, which fails the whole chunk. A biome there is the generator's
 * biome source's answer (the chunk's biomes are filled from it), so a read outside the region asks the source instead of throwing. Reads inside the
 * region are unchanged.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionFarBiomeMixin implements LevelReader {
    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        WorldGenRegion self = (WorldGenRegion) (Object) this;
        int chunkX = QuartPos.toSection(quartX), chunkZ = QuartPos.toSection(quartZ);
        if (!self.hasChunk(chunkX, chunkZ)) return self.getUncachedNoiseBiome(quartX, quartY, quartZ);
        // LevelReader's own body
        ChunkAccess chunk = self.getChunk(chunkX, chunkZ, ChunkStatus.BIOMES, false);
        return chunk != null ? chunk.getNoiseBiome(quartX, quartY, quartZ) : self.getUncachedNoiseBiome(quartX, quartY, quartZ);
    }
}
