package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.util.OwnMethods;

/** {@code getMaxInPortalTime()} of a 1.7.10 or 1.12.2 mod's entity: the ticks it stands in a nether portal before it travels. */
public final class OldPortalWait {
    private OldPortalWait() {}

    /** The mod's own answer, or null when the entity is not a mod's or its class does not answer itself (the modern wait applies). */
    public static Integer of(Entity entity) {
        try {
            if (entity instanceof org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHost host) {
                var legacy = host.mcc$legacy();
                return legacy != null && answers(legacy.getClass()) ? legacy.getMaxInPortalTime() : null;
            }
            if (entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122 host) {
                var legacy = host.mcc$legacy();
                return legacy != null && answers(legacy.getClass()) ? legacy.getMaxInPortalTime() : null;
            }
        } catch (RuntimeException | LinkageError e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Entities").debug("getMaxInPortalTime of {} failed", entity.getType(), e);
        }
        return null;
    }

    /** Whether a mod's class (not the layer's own base classes) declares the method. */
    static boolean answers(Class<?> type) {
        for (Class<?> c = type; c != null && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            if (OwnMethods.declares(c, "getMaxInPortalTime")) return true;
        }
        return false;
    }
}
