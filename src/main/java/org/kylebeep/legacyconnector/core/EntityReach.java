package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * The old games' {@code World.MAX_ENTITY_RADIUS}: how far from a box they looked for the position of an entity that reaches into it. A mod with a very
 * large entity (a rocket) raises it. The modern query looks 2 blocks around the box; a query of a mod that raised the value searches a wider box and
 * keeps what touches the box it asked about.
 */
public final class EntityReach {
    private EntityReach() {}

    private static final double GAME = 2.0D, LIMIT = 64.0D;

    /** The box to search for {@code asked} with the mod's radius: {@code asked} itself while the radius is the game's. */
    public static AABB search(AABB asked, double radius) {
        return radius > GAME ? asked.inflate(Math.min(radius, LIMIT) - GAME) : asked;
    }

    public static boolean touches(Entity entity, AABB asked, AABB searched) {
        return searched == asked || entity.getBoundingBox().intersects(asked);
    }
}
