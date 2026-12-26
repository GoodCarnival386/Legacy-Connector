package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.compat.SodiumDrawnAir;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"; not legacy code): the meshing task leaves out every air state without a block entity
 * ({@code ChunkBuilderMeshingTask.execute}: {@code blockState.isAir() && !blockState.hasBlockEntity()}). A legacy mod's air block with a model
 * ({@link SodiumDrawnAir}) was invisible with Sodium only (issue 727, a force field between two emitters). Does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class SodiumMeshingDrawnAirMixin {
    @WrapOperation(method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z", remap = false),
            remap = false, require = 0)
    private boolean legacyconnector$drawnAir(BlockState state, Operation<Boolean> original) {
        return SodiumDrawnAir.skipped(original.call(state), state);
    }
}
