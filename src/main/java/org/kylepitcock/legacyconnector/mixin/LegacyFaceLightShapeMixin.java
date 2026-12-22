package org.kylepitcock.legacyconnector.mixin;

import java.util.BitSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.util.FaceLightShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Smooth lighting of legacy models that reach out of their block's cell: {@link FaceLightShape}. The flags are already set from the real bounds. */
@Mixin(ModelBlockRenderer.class)
public class LegacyFaceLightShapeMixin {
    @Inject(method = "calculateShape", at = @At("RETURN"), require = 0)
    private void legacyconnector$lightWithinCell(BlockAndTintGetter level, BlockState state, BlockPos pos, int[] vertices, Direction direction, float[] shape,
            BitSet shapeFlags, CallbackInfo ci) {
        if (shape != null) FaceLightShape.contain(state.getBlock(), shape);
    }
}
