package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyRespawn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The search for a player's respawn place goes through 1.20.1's {@code Player} method, where mods' hooks are ({@link LegacyRespawn}). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRespawnLegacy1201Mixin {
    @WrapOperation(method = "findRespawnPositionAndUseSpawnBlock", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;findRespawnAndUseSpawnBlock(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;FZZ)Ljava/util/Optional;"))
    private Optional<ServerPlayer.RespawnPosAngle> legacyconnector$oldSearch(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory,
            Operation<Optional<ServerPlayer.RespawnPosAngle>> original) {
        return LegacyRespawn.find((LegacyRespawn.Finder) this, level, pos, angle, forced, keepInventory,
                () -> original.call(level, pos, angle, forced, keepInventory));
    }
}
