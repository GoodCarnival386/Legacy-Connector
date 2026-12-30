package legacyconnector.v1_12_2.net.minecraft.entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.SpawnPlacementType;

/** 1.12.2 table of where each creature class spawns: on the ground unless registered otherwise (squids and guardians in water). */
public final class EntitySpawnPlacementRegistry {
    private static final Map<Class<?>, SpawnPlacementType> ENTITY_PLACEMENTS = new ConcurrentHashMap<>();

    static {
        ENTITY_PLACEMENTS.put(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid.class, SpawnPlacementType.IN_WATER);
        ENTITY_PLACEMENTS.put(legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian.class, SpawnPlacementType.IN_WATER);
    }

    private EntitySpawnPlacementRegistry() {}

    /** Where the creature class spawns (that class itself: a subclass of a squid is on the ground until it is registered). */
    public static SpawnPlacementType getPlacementForEntity(Class<?> entityClass) {
        return entityClass == null ? SpawnPlacementType.ON_GROUND : ENTITY_PLACEMENTS.getOrDefault(entityClass, SpawnPlacementType.ON_GROUND);
    }

    /** The first registration of a class stays. */
    public static void setPlacementType(Class<?> entityClass, SpawnPlacementType placementType) {
        if (entityClass != null && placementType != null) ENTITY_PLACEMENTS.putIfAbsent(entityClass, placementType);
    }
}
