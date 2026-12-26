package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_13_2.migrate.OldConnect1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.13.2's {@code canBeConnectedTo} ({@link OldConnect1132}): asked where fences, walls and panes look at a neighbour's face. It only adds connections. */
@Mixin({FenceBlock.class, WallBlock.class, IronBarsBlock.class})
public abstract class OldConnect1132Mixin {
    @WrapOperation(method = {"getStateForPlacement", "updateShape", "sideUpdate"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isFaceSturdy(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"),
            require = 0)
    private boolean legacyconnector$askOldBlock(BlockState neighbour, BlockGetter level, BlockPos pos, Direction face, Operation<Boolean> original) {
        return original.call(neighbour, level, pos, face) || OldConnect1132.connects((Block) (Object) this, neighbour, level, pos, face);
    }
}
