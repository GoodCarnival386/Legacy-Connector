package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.kylebeep.legacyconnector.core.ExplosionDrops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Legacy harvest-drop handlers see what an explosion drops ({@link ExplosionDrops}). */
@Mixin(BlockBehaviour.class)
public abstract class ExplosionHarvestMixin {
    @WrapOperation(method = "onExplosionHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;"
            + "getDrops(Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;"), require = 0)
    private List<ItemStack> legacyconnector$harvest(BlockState state, LootParams.Builder params, Operation<List<ItemStack>> original,
            @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return ExplosionDrops.through(level, pos, state, original.call(state, params));
    }
}
