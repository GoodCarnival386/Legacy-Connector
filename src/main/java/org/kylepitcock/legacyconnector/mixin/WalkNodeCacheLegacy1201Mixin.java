package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.PathHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** 1.20.1's {@code WalkNodeEvaluator.getBlockPathType(mob, pos)} (the cached type of the mob's box at a block, an E row), and the cache for {@link PathHooks1201}. */
@Mixin(value = WalkNodeEvaluator.class, priority = 100)
public abstract class WalkNodeCacheLegacy1201Mixin implements PathHooks1201.Cached {
    @Shadow
    protected abstract PathType getCachedPathType(int x, int y, int z);

    @Override
    public PathType legacyconnector$cachedPathType(int x, int y, int z) {
        return this.getCachedPathType(x, y, z);
    }

    private PathType getBlockPathType(Mob mob, BlockPos pos) {
        return this.getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
    }
}
