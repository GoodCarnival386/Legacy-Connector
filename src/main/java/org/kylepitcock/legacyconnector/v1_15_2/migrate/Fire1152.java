package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.Entity;

/**
 * {@code Entity.burn(amount)} of 1.15 and older: an entity standing in fire took its damage through this method, which mods override to make an
 * entity fire proof or to burn it their own way. Since 1.16 the fire block hurts the entity itself; {@code BaseFireBlockBurns1152Mixin} asks an
 * entity with an override of its own instead.
 */
public final class Fire1152 {
    private Fire1152() {}

    /** Put on a translated entity class that overrides {@code burn} (forward/1.15.2/mc-bridges.tsv). */
    public interface Burns {
        void burn(int amount);
    }

    /** {@code super.burn(amount)}: fire damage, unless the entity does not burn. */
    public static void superBurn(Object self, int amount) {
        if (self instanceof Entity entity && !entity.fireImmune()) entity.hurt(entity.damageSources().inFire(), amount);
    }

    /** {@code entity.burn(amount)}. */
    public static void burn(Entity entity, int amount) {
        if (entity instanceof Burns own) own.burn(amount);
        else superBurn(entity, amount);
    }
}
