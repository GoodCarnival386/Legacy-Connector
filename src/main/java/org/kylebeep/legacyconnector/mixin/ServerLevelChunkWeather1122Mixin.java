package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionTime1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A 1.7.10 or 1.12.2 dimension's provider, or a 1.14 or 1.15 {@code Dimension}, says in which chunks lightning strikes and snow and ice form ({@code canDoLightning}, {@code canDoRainSnowIce}), and at which place ({@code canBlockFreeze}, {@code canSnowAt}). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelChunkWeather1122Mixin {
    @ModifyExpressionValue(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isThundering()Z"), require = 0)
    private boolean legacyconnector$providerLightning(boolean thundering, @Local(argsOnly = true) LevelChunk chunk) {
        ServerLevel level = (ServerLevel) (Object) this;
        return thundering && org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionTime1710.lightning(level, chunk.getPos().x, chunk.getPos().z)
                && DimensionTime1122.lightning(level, chunk.getPos().x, chunk.getPos().z)
                && org.kylebeep.legacyconnector.v1_15_2.world.ModDimensions1152.lightning(level, chunk.getPos().x, chunk.getPos().z);
    }

    @Inject(method = "tickPrecipitation", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$providerSnowAndIce(BlockPos pos, CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionTime1710.snowAndIce(level, pos.getX() >> 4, pos.getZ() >> 4)
                || !DimensionTime1122.snowAndIce(level, pos.getX() >> 4, pos.getZ() >> 4)
                || !org.kylebeep.legacyconnector.v1_15_2.world.ModDimensions1152.snowAndIce(level, pos.getX() >> 4, pos.getZ() >> 4)) ci.cancel();
    }

    @WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean legacyconnector$providerFreezes(Biome biome, LevelReader reader, BlockPos pos, Operation<Boolean> original) {
        Boolean own = legacyconnector$forms(pos, true);
        return own != null ? own : original.call(biome, reader, pos);
    }

    @WrapOperation(method = "tickPrecipitation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/Biome;shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean legacyconnector$providerSnows(Biome biome, LevelReader reader, BlockPos pos, Operation<Boolean> original) {
        Boolean own = legacyconnector$forms(pos, false);
        return own != null ? own : original.call(biome, reader, pos);
    }

    @Unique
    private Boolean legacyconnector$forms(BlockPos pos, boolean ice) {
        ServerLevel level = (ServerLevel) (Object) this;
        Boolean own = org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionTime1710.forms(level, pos, ice);
        return own != null ? own : DimensionTime1122.forms(level, pos, ice);
    }
}
