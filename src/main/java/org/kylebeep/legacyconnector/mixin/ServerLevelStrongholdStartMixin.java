package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import org.kylebeep.legacyconnector.core.worldgen.LevelBoundGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The strongholds of a level whose biomes an old mod's world answers are searched when the level loads ({@link LevelBoundGenerator#register}), not in
 * the constructor, where that world does not exist yet. Whoever asks for a place before that still starts the search (the game does it itself).
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelStrongholdStartMixin {
    @WrapWithCondition(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;ensureStructuresGenerated()V"))
    private boolean legacyconnector$onceTheLevelLoads(ChunkGeneratorStructureState state) {
        return !LevelBoundGenerator.needsLevel(((ServerLevel) (Object) this).getChunkSource().getGenerator().getBiomeSource());
    }
}
