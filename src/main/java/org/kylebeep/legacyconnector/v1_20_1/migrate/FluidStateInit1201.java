package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.kylebeep.legacyconnector.core.worldgen.LegacyFeatureGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A hosted legacy block that threw from {@code getFluidState} while its states cached it. A mod's fluid block that builds its states on first use
 * reads its fluid right at the registry freeze, where an exception ends the game for every mod. The state is left dry and the exception logged
 * once; data pack loading caches the states again ({@code Blocks.rebuildCache}), so a fluid that is there by then is picked up. Blocks of native
 * mods and vanilla keep failing as they do without this layer.
 */
public final class FluidStateInit1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Forge1201");
    private static final Set<Class<?>> REPORTED = ConcurrentHashMap.newKeySet();

    private FluidStateInit1201() {}

    public static FluidState failed(Block block, Throwable error) {
        if (!LegacyFeatureGuard.isLegacy(block)) {
            if (error instanceof RuntimeException r) throw r;
            throw (Error) error;
        }
        if (REPORTED.add(block.getClass())) {
            LOG.warn("Legacy block {} could not say which fluid it holds while its states were cached; its states stay dry until they are cached again",
                    block.getClass().getName(), error);
        }
        return Fluids.EMPTY.defaultFluidState();
    }
}
