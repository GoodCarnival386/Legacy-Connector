package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.kylebeep.legacyconnector.v1_20_1.migrate.FluidStateInit1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A legacy block whose {@code getFluidState} fails while the registries freeze (a fluid it reads late is missing) does not stop the game. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateFluidInitGuardMixin {
    @WrapOperation(method = "initCache", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;getFluidState(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState legacyconnector$fluidStateOrEmpty(Block block, BlockState state, Operation<FluidState> original) {
        try {
            return original.call(block, state);
        } catch (RuntimeException | LinkageError e) {
            return FluidStateInit1201.failed(block, e);
        }
    }
}
