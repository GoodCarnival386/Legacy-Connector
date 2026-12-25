package org.kylebeep.legacyconnector.mixin.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MOD COMPAT (MoreCulling): it works out one culling shape per block state, asked in an empty level. A block whose shape depends on its place
 * ({@code dynamicShape}, e.g. one that asks its block entity) may answer a full cube there, and the faces of its neighbours were left out: the
 * ground under Immersive Engineering's toolbox and charging station was a hole with the sky in it. The game itself (and Sodium) asks such a
 * block at its position; so does this, as {@code Block.shouldRenderFace} does, but without the cache per pair of states, because the answer is
 * not the states' alone. Blocks with a fixed shape keep MoreCulling's own answer.
 */
@Pseudo
@Mixin(targets = "ca.fxco.moreculling.utils.CullingUtils", remap = false)
public abstract class MoreCullingDynamicShapeMixin {
    @Inject(method = "shouldDrawFace", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void legacyconnector$askAtThePosition(BlockGetter level, BlockState state, BlockState neighbour, BlockPos pos,
            BlockPos neighbourPos, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (!neighbour.getBlock().hasDynamicShape() && !state.getBlock().hasDynamicShape()) return;
        if (!neighbour.canOcclude()) {
            cir.setReturnValue(true);
            return;
        }
        VoxelShape own = state.getFaceOcclusionShape(level, pos, side);
        cir.setReturnValue(own.isEmpty()
                || Shapes.joinIsNotEmpty(own, neighbour.getFaceOcclusionShape(level, neighbourPos, side.getOpposite()), BooleanOp.ONLY_FIRST));
    }
}
