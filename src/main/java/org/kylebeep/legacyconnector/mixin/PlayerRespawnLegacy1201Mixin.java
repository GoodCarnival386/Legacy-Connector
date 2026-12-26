package org.kylebeep.legacyconnector.mixin;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyRespawn;
import org.spongepowered.asm.mixin.Mixin;

/** 1.20.1's {@code Player.findRespawnPositionAndUseSpawnBlock} for mods' hooks (E and M rows; {@link LegacyRespawn}). Applied before mods' mixins (priority). */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerRespawnLegacy1201Mixin implements LegacyRespawn.Finder {
    private static Optional<Vec3> lc$findRespawn(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory) {
        return LegacyRespawn.vanilla(level, pos, angle, forced, keepInventory);
    }

    @Override
    public Optional<Vec3> lc$findRespawnOf(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory) {
        return lc$findRespawn(level, pos, angle, forced, keepInventory);
    }
}
