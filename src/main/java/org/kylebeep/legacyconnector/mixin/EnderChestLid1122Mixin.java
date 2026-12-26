package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ChestLidSolidFaceMixin} for the ender chest, which only 1.12.2's Forge asked the same way (1.7.10 asked for a normal cube, as the game does). */
@Mixin(EnderChestBlock.class)
public abstract class EnderChestLid1122Mixin {
    @WrapOperation(method = "useWithoutItem", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isRedstoneConductor(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean legacyconnector$lid(BlockState above, BlockGetter level, BlockPos pos, Operation<Boolean> original) {
        Boolean own = above.getBlock() instanceof Legacy1122Block f ? f.mcc$shutsChest(above, level, pos) : null;
        return own != null ? own : original.call(above, level, pos);
    }
}
