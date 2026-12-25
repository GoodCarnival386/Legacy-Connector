package org.kylebeep.legacyconnector.core.worldgen;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.slf4j.LoggerFactory;

/**
 * Feature listed in every generated legacy biome (vegetal decoration step): lets the legacy family apply the legacy
 * biome's surface blocks and run its own decorator for the chunk.
 */
public class LegacyBiomeFeature extends Feature<NoneFeatureConfiguration> {
    public interface Hook {
        boolean decorate(FeaturePlaceContext<NoneFeatureConfiguration> ctx);
    }

    private static final List<Hook> HOOKS = new CopyOnWriteArrayList<>();
    private static final ThreadLocal<Boolean> RUNNING = new ThreadLocal<>();

    public LegacyBiomeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    /**
     * Whether this thread decorates a chunk for this feature. The biomes that list it also list the ores and springs of the vanilla biome they stand
     * for, so a legacy decorator that runs here must not make those a second time.
     */
    public static boolean running() {
        return RUNNING.get() != null;
    }

    /** Runs a decoration as this feature does. */
    public static <T> T decorating(java.util.function.Supplier<T> work) {
        Boolean before = RUNNING.get();
        RUNNING.set(Boolean.TRUE);
        try {
            return work.get();
        } finally {
            if (before == null) RUNNING.remove();
        }
    }

    public static void addHook(Hook hook) {
        HOOKS.add(hook);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        org.kylebeep.legacyconnector.core.ServerWork.enter(); // server work on a generation worker (see ServerWork)
        try {
            org.kylebeep.legacyconnector.core.SafeLog.repair(); // a thread whose log4j state broke (see SafeLog)
            boolean any = false;
            for (Hook h : HOOKS) {
                try {
                    any |= decorating(() -> h.decorate(ctx));
                } catch (RuntimeException | LinkageError e) {
                    GenerationFailures.report(LoggerFactory.getLogger("LegacyConnector/WorldGen"), "biome decoration", null, ctx.origin().toShortString(), e);
                }
            }
            return any;
        } finally {
            org.kylebeep.legacyconnector.core.ServerWork.exit();
        }
    }
}
