package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** The path type cache of 1.20.1's node evaluators for mods' mixins. */
public final class PathHooks1201 {
    private PathHooks1201() {
    }

    /** Implemented by the layer's mixin on {@code WalkNodeEvaluator}. */
    public interface Cached {
        PathType legacyconnector$cachedPathType(int x, int y, int z);
    }

    /** {@code getCachedBlockPathType(x, y, z)}: 1.21.1's protected {@code getCachedPathType} (the flying evaluator overrides it with its own cache). */
    public static PathType cachedPathType(WalkNodeEvaluator evaluator, int x, int y, int z) {
        return ((Cached) evaluator).legacyconnector$cachedPathType(x, y, z);
    }
}
