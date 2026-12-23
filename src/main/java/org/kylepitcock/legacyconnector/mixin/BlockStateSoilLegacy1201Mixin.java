package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.TriState;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PlantSoil1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * What a plant asks of the block under it. The block answers first, as NeoForge's inherited method does; one without an answer is asked Forge's old question
 * when a translated mixin hooks it ({@link PlantSoil1201}).
 */
@Mixin(value = BlockState.class, priority = 100)
public abstract class BlockStateSoilLegacy1201Mixin {
    /** 0 not asked yet, 1 nobody hooks the method, 2 a translated mixin does. */
    @Unique
    private static byte legacyconnector$soilPath;

    public TriState canSustainPlant(BlockGetter level, BlockPos pos, Direction facing, BlockState plant) {
        BlockState state = (BlockState) (Object) this;
        TriState answer = state.getBlock().canSustainPlant(state, level, pos, facing, plant);
        if (!answer.isDefault()) return answer;
        if (legacyconnector$soilPath == 0) legacyconnector$soilPath = LegacyHookTargets.hooked("net/minecraft/world/level/block/Block", "canSustainPlant",
                "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;"
                        + "Llegacyconnector/v1_20_1/net/minecraftforge/common/IPlantable;)Z") ? (byte) 2 : (byte) 1;
        return legacyconnector$soilPath == 1 ? answer : PlantSoil1201.ask((PlantSoil1201.Old) state.getBlock(), state, level, pos, facing, plant);
    }
}
