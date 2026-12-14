package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 1.20.1's {@code HealthBoostMobEffect}, removed in 1.21: a public effect class mods made instances of (and subclassed) for effects that raise the
 * maximum health. Its one rule, lowering the health to the new maximum when the effect ends, is part of every attribute change in 1.21.1
 * ({@code LivingEntity.onAttributeUpdated} clamps the health when {@code MAX_HEALTH} drops), so a plain effect with a public constructor does the same.
 */
public class LegacyHealthBoostMobEffect extends MobEffect {
    public LegacyHealthBoostMobEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
