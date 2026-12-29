package org.kylebeep.legacyconnector.core.entity;

import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;

/**
 * An end portal asks an entity that an old mod held back again in the next tick.
 *
 * <p>Up to 1.20.1 the end portal block called {@code changeDimension} in every tick an entity touched it, without a portal cooldown. 1.21.1 starts the cooldown
 * before the one call, and standing in the portal renews it: a mod that lets the player go only after a cutscene or once a condition is met was never asked
 * again. The cooldown is dropped only when an old mod had its say and the entity stayed; what a 1.21.1 mod refuses, and nether portals (which had the cooldown
 * before, too), are left as they are.</p>
 */
public final class EndPortalAsks {
    private EndPortalAsks() {}

    private static final class Journey {
        final Entity entity;
        final Journey outer;
        boolean oldMod;

        Journey(Entity entity, Journey outer) {
            this.entity = entity;
            this.outer = outer;
        }
    }

    private static final ThreadLocal<Journey> CURRENT = new ThreadLocal<>();

    /** The journey a portal starts: {@code portal} is the game's portal object, {@code move} its {@code changeDimension} call. */
    public static Entity journey(Object portal, Entity entity, Supplier<Entity> move) {
        if (!(portal instanceof EndPortalBlock)) return move.get();
        Level from = entity.level();
        Journey journey = new Journey(entity, CURRENT.get());
        CURRENT.set(journey);
        try {
            return move.get();
        } finally {
            if (journey.outer == null) CURRENT.remove();
            else CURRENT.set(journey.outer);
            if (journey.oldMod && !entity.isRemoved() && entity.level() == from) entity.setPortalCooldown(0);
        }
    }

    /** An old mod's handler of {@code changeDimension} is asked about the journey under way; does nothing outside of an end portal's. */
    public static void oldModAsked() {
        Journey journey = CURRENT.get();
        if (journey != null) journey.oldMod = true;
    }

    /** An old mod's listener refused this entity's journey. */
    public static void oldModRefused(Entity entity) {
        Journey journey = CURRENT.get();
        if (journey != null && journey.entity == entity) journey.oldMod = true;
    }
}
