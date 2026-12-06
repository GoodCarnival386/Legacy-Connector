package org.kylepitcock.legacyconnector.compat.mods.ports;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** MOD-SPECIFIC: runtime side of the GeoChests fixes ({@code loader/.../compat/ports/GeoChestsFixes}). */
public final class GeoChestsHooks {
    private GeoChestsHooks() {}

    /**
     * The lowest y offset of a geochest's swap cube, for its exclude ranges: {@code 1 - size} with Swap Down, else 0 (1.7.10 left the
     * downward shift out of the ranges, so a nested chest's cube could be swapped twice).
     */
    public static int cubeKMin(Object chest) {
        try {
            boolean down = Boolean.TRUE.equals(Reflect.get(chest, "m_digDown"));
            int size = (Integer) Reflect.get(chest, "m_size");
            return down ? 1 - size : 0;
        } catch (RuntimeException e) {
            return (Integer) Reflect.get(chest, "m_kMin");
        }
    }

    /**
     * A stored entity coming back next to its live copy gets a fresh UUID (the modern level refuses a second entity with the same UUID,
     * so it was lost; 1.7.10 allowed duplicates).
     */
    public static void freshUuid(World world, Entity entity) {
        if (world == null || entity == null || entity.mcc$entity == null) return;
        if (!(world.mcc$liveLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (level.getEntity(entity.mcc$entity.getUUID()) != null) entity.mcc$entity.setUUID(java.util.UUID.randomUUID());
    }
}
