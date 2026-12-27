package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.kylebeep.legacyconnector.core.ServerWork;
import org.kylebeep.legacyconnector.core.worldgen.DeniedKinds;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The scope of a chunk's answers to the denied population kinds ({@link DeniedKinds}): one biome decoration, also when it throws. It is the server's work
 * ({@link ServerWork#step}) too when another mod decorates its far land without the game's generation steps.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkDecorationAnswersMixin {
    @WrapMethod(method = "applyBiomeDecoration")
    private void legacyconnector$answersOfOneChunk(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, Operation<Void> original) {
        ServerWork.step(() -> {
            DeniedKinds.decorating(level, chunk.getPos().x, chunk.getPos().z, () -> original.call(level, chunk, structures));
            return null;
        });
    }
}
