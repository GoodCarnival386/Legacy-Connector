package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.slf4j.LoggerFactory;

/**
 * The rules of a 1.7.10 world a mod's mixin replaced as a whole ({@code @Overwrite} of {@code World.canSnowAtBody} and the like: seasons that bring snow to
 * warm biomes). The loader applies such a mixin to the API's World ({@code LegacyMixinConfigs.WORLD_RULES}); the modern game's weather asks here.
 * Without such a mod each question is one read of a constant.
 */
public final class WorldRules1710 {
    private static final Class<?>[] FLAGGED = {int.class, int.class, int.class, boolean.class};
    private static final boolean SNOWS = replaced(World.class, "canSnowAtBody", FLAGGED), FREEZES = replaced(World.class, "canBlockFreezeBody", FLAGGED),
            RAINS = replaced(World.class, "canLightningStrikeAt", int.class, int.class, int.class);
    private static final ThreadLocal<Boolean> ASKING = new ThreadLocal<>();
    private static volatile boolean failed;

    private WorldRules1710() {}

    /** Whether a mixin put its own body into the method. */
    static boolean replaced(Class<?> type, String name, Class<?>... params) {
        try {
            Method m = type.getDeclaredMethod(name, params);
            for (Annotation a : m.getDeclaredAnnotations()) if (a.annotationType().getSimpleName().equals("MixinMerged")) return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
        return false;
    }

    /** Whether ice or snow forms at a place, or null when no mod replaced the rule. */
    public static Boolean forms(Level level, BlockPos pos, boolean ice) {
        if (!(ice ? FREEZES : SNOWS)) return null;
        return ask(() -> {
            World w = World.mcc$wrap(level);
            return ice ? w.canBlockFreezeBody(pos.getX(), pos.getY(), pos.getZ(), true) : w.canSnowAtBody(pos.getX(), pos.getY(), pos.getZ(), true);
        });
    }

    /** Whether what falls on a place is snow (its temperature alone, without light and ground), or null when no mod replaced the rule. */
    public static Boolean fallsAsSnow(Level level, BlockPos pos) {
        return SNOWS ? ask(() -> World.mcc$wrap(level).canSnowAtBody(pos.getX(), pos.getY(), pos.getZ(), false)) : null;
    }

    /** Whether rain falls on a place, or null when no mod replaced the rule. */
    public static Boolean rains(Level level, BlockPos pos) {
        return RAINS && level.isRaining() ? ask(() -> World.mcc$wrap(level).canLightningStrikeAt(pos.getX(), pos.getY(), pos.getZ())) : null;
    }

    /** The mod's answer; null inside such an answer (the mod asks the game what it would say) and after a failure. */
    private static Boolean ask(Supplier<Boolean> rule) {
        if (failed || ASKING.get() != null) return null;
        ASKING.set(Boolean.TRUE);
        try {
            return rule.get();
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            LoggerFactory.getLogger("LegacyConnector").warn("A mod's own rule for snow, ice or rain failed; the game's are used", e);
            return null;
        } finally {
            ASKING.remove();
        }
    }
}
