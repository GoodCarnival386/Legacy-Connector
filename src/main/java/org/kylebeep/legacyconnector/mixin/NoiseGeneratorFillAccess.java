package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The generator's land for a chunk, made on the asking thread (see {@code OldLandMaker}). */
@Mixin(NoiseBasedChunkGenerator.class)
public interface NoiseGeneratorFillAccess {
    @Invoker("doFill")
    ChunkAccess legacyconnector$fill(Blender blender, StructureManager structures, RandomState random, ChunkAccess chunk, int minCellY, int cells);
}
