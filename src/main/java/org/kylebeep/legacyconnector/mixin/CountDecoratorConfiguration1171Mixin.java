package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.spongepowered.asm.mixin.Mixin;

/**
 * To 1.17 {@code CountConfiguration} was the configuration of a decorator too, not only of a feature: a mod's own decorator that takes one
 * ({@code Placements1171.ModDecorator}) reads it from data as a {@link DecoratorConfiguration1171}. Without the interface every feature placed by such
 * a decorator, and every biome holding one of them, was left out of the world's data.
 */
@Mixin(CountConfiguration.class)
public abstract class CountDecoratorConfiguration1171Mixin implements DecoratorConfiguration1171 {
}
