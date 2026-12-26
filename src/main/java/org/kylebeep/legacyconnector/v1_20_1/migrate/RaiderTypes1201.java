package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raid;
import org.kylebeep.legacyconnector.core.LegacyEnums;

/**
 * Raider types whose name a mod computes ({@code RaiderType.create(entityType.getDescriptionId(), ...)}), so that none could be declared ahead: they are
 * made when the mod asks, as Forge did. A raid reads the types from their own array each wave and knows no more of them than their entity type and
 * counts, so a type made after the start takes part like the game's.
 */
final class RaiderTypes1201 {
    private RaiderTypes1201() {}

    /** The type of that name (one per name, also when a world is opened again), or null when it could not be made. */
    static synchronized Raid.RaiderType create(String name, EntityType<?> type, int[] counts) {
        Raid.RaiderType made = LegacyEnums.create(Raid.RaiderType.class, name, new Class<?>[] {EntityType.class, int[].class}, new Object[] {type, counts});
        if (made == null) return null;
        try {
            // Raid walks this copy, not values()
            Field walked = Raid.RaiderType.class.getDeclaredField("VALUES");
            LegacyEnums.setFailsafeFieldValue(walked, null, Raid.RaiderType.values());
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("Legacy Connector: raids will not call the raider type {}", name, e);
        }
        return made;
    }
}
