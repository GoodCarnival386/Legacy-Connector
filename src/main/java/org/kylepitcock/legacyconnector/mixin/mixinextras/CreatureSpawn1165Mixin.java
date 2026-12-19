package org.kylepitcock.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Hooks1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge 36 replaced the on-ground spawn check's {@code state.isValidSpawn(world, below, type)} about the block under the mob with
 * {@code state.canCreatureSpawn(world, below, ON_GROUND, type)}, which mods' blocks override (that was the only place Forge asked it; the mob's own
 * spawn rule and nether portals kept the plain predicate). 1.21.1 has no such block method: a block of a 1.16 mod that overrides it
 * ({@link Hooks1165.CreatureSpawn}, marked by the loader) is asked at the same place. Spawners, natural and chunk spawning all go through this check.
 */
@Mixin(targets = "net.minecraft.world.entity.SpawnPlacementTypes$1")
public abstract class CreatureSpawn1165Mixin {
    @WrapOperation(method = "isSpawnPositionOk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isValidSpawn("
            + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntityType;)Z"), require = 0)
    private boolean legacyconnector$canCreatureSpawn(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type, Operation<Boolean> original) {
        if (state.getBlock() instanceof Hooks1165.CreatureSpawn own) return own.canCreatureSpawn(state, level, pos, SpawnPlacementTypes.ON_GROUND, type);
        return original.call(state, level, pos, type);
    }
}
