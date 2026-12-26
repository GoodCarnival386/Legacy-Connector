package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.vb1_7_3.VanillaSwapB173;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Walking and landing on a vanilla block a Beta mod replaced ({@link VanillaSwapB173}). Beta trampled farmland by walking; its landing did only the damage. */
@Mixin(Entity.class)
public abstract class VanillaSwapEntityB173Mixin {
    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V"))
    private void legacyconnector$beta_stepOn(Block block, Level level, BlockPos pos, BlockState state, Entity entity, Operation<Void> original) {
        var swap = VanillaSwapB173.of(state);
        if (swap == null || !swap.stepOn(level, pos, entity)) original.call(block, level, pos, state, entity);
    }

    @WrapOperation(method = "checkFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;fallOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;F)V"))
    private void legacyconnector$beta_fallOn(Block block, Level level, BlockState state, BlockPos pos, Entity entity, float distance, Operation<Void> original) {
        var swap = VanillaSwapB173.of(state);
        if (swap != null && swap.stepped()) entity.causeFallDamage(distance, 1.0F, level.damageSources().fall());
        else original.call(block, level, state, pos, entity, distance);
    }
}
