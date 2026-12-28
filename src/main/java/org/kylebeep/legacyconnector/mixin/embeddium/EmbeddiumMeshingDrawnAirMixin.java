package org.kylebeep.legacyconnector.mixin.embeddium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.compat.SodiumDrawnAir;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** PACK COMPAT (Embeddium 1.0, mod id "embeddium"; not legacy code): {@code SodiumMeshingDrawnAirMixin} at Embeddium's place for it. */
@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.impl.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class EmbeddiumMeshingDrawnAirMixin {
    private static final String EXECUTE = "execute(Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildContext;Lorg/embeddedt/embeddium/impl/util/task/CancellationToken;)"
            + "Lorg/embeddedt/embeddium/impl/render/chunk/compile/ChunkBuildOutput;";

    @WrapOperation(method = EXECUTE, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isAir()Z", remap = false),
            remap = false, require = 0)
    private boolean legacyconnector$drawnAir(BlockState state, Operation<Boolean> original) {
        return SodiumDrawnAir.skipped(original.call(state), state);
    }
}
