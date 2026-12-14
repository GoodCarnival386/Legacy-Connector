package org.kylepitcock.legacyconnector.api;

import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.api.internal.Hosting;

/**
 * Entity conversion between modern entities and the legacy views legacy mods see (API 0.5). A legacy entity is an opaque {@code Object}:
 * an instance of the legacy version's {@code net.minecraft.entity.Entity}; use it with {@link LegacyAccess}.
 */
public final class LegacyEntities {
    private LegacyEntities() {}

    /**
     * The legacy view of {@code modern}, made when there is none yet: the same object for the same entity while it lives, so legacy code
     * keying by entity identity keeps working. {@code null} for {@code null}. Forge 1.20.1 mods use modern entities: {@code modern} itself.
     */
    public static Object toLegacy(Entity modern, LegacyVersion version) {
        return Hosting.entityToLegacy(modern, version, true);
    }

    /** The legacy view of {@code modern} if one exists already, else {@code null} (nothing is created: cheap in per-tick code). */
    public static Object existing(Entity modern, LegacyVersion version) {
        return Hosting.entityToLegacy(modern, version, false);
    }

    /** The modern entity behind a legacy one, or {@code null} (not a legacy entity, or one not in a world yet). */
    public static Entity fromLegacy(Object legacyEntity) {
        return Hosting.entityFromLegacy(legacyEntity);
    }
}
