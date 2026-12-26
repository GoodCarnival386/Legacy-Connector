package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Fire1152;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A 1.13 to 1.15 block that says it burns (Forge's {@code isBurning}) burns the entities inside it; nothing in the modern game asks it. */
@Mixin(Entity.class)
public abstract class BurningBlocks1152Mixin {
    @WrapOperation(method = "checkInsideBlocks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;entityInside(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)V"),
            require = 0)
    private void legacyconnector$burningBlock(BlockState state, Level level, BlockPos pos, Entity entity, Operation<Void> original) {
        original.call(state, level, pos, entity);
        if (state.getBlock() instanceof Fire1152.BurningBlock) Fire1152.inside(state, level, pos, entity);
    }
}
