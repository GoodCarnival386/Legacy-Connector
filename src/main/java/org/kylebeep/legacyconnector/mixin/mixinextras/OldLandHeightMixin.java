package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.OptionalInt;
import java.util.function.Predicate;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.apache.commons.lang3.mutable.MutableObject;
import org.kylebeep.legacyconnector.core.worldgen.OldLand;
import org.spongepowered.asm.mixin.Mixin;

/** {@code getBaseHeight} and {@code getBaseColumn} know the land old mods shape ({@link OldLand}). */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class OldLandHeightMixin {
    @WrapMethod(method = "iterateNoiseColumn")
    private OptionalInt legacyconnector$oldLand(LevelHeightAccessor level, RandomState random, int x, int z, MutableObject<NoiseColumn> column,
            Predicate<BlockState> stop, Operation<OptionalInt> original) {
        var land = ((OldLand.Keeper) (Object) random).legacyconnector$oldLand();
        var answer = land == null ? null : land.answer(level, x, z, column, stop);
        return answer != null ? answer : original.call(level, random, x, z, column, stop);
    }
}
