package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.SolidFaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whether the block over a chest keeps it shut: old Forge asked that block (its solid bottom), the modern game asks whether it conducts redstone. */
@Mixin(ChestBlock.class)
public abstract class ChestLidSolidFaceMixin {
    @WrapOperation(method = "isBlockedChestByBlock", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isRedstoneConductor(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean legacyconnector$lid(BlockState above, BlockGetter level, BlockPos pos, Operation<Boolean> original) {
        Boolean own = above.getBlock() instanceof SolidFaces f ? f.mcc$shutsChest(above, level, pos) : null;
        return own != null ? own : original.call(above, level, pos);
    }
}
