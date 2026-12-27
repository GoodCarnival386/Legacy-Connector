package org.kylebeep.legacyconnector.core;

import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * The breath an old mod writes for a player whose head is out of the water. Up to 1.12.2 every tick on land filled it up again, so such a number was gone
 * before anyone saw it; since 1.13 it comes back bit by bit, and the bubbles show until it is full. A mod that gives its hero 280 each tick had them on
 * the screen all the time.
 */
public final class LandBreath {
    private final int air;
    private final int tick;

    private LandBreath(int air, int tick) {
        this.air = air;
        this.tick = tick;
    }

    /** Writes the breath: the game's number under water, a full one on land. Returns what the mod reads back until the next tick, or null for the game's. */
    public static LandBreath put(Entity entity, int air, BooleanSupplier headInWater) {
        if (entity instanceof Player player && player.isAlive() && air < player.getMaxAirSupply() && !headInWater.getAsBoolean()) {
            player.setAirSupply(player.getMaxAirSupply());
            return new LandBreath(air, player.tickCount);
        }
        entity.setAirSupply(air);
        return null;
    }

    public static int read(LandBreath written, Entity entity) {
        return written != null && written.tick == entity.tickCount ? written.air : entity.getAirSupply();
    }
}
