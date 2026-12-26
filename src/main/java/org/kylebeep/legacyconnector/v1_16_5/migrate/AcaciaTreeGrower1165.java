package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** 1.16's {@code AcaciaTree} (Mojang: {@code AcaciaTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.ACACIA} ({@link VanillaTreeGrower1165}). */
public class AcaciaTreeGrower1165 extends VanillaTreeGrower1165 {
    public AcaciaTreeGrower1165() {
        super(TreeGrower.ACACIA);
    }

    // declared here for mixins that target this class
    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return super.getConfiguredFeature(random, hasFlowers);
    }
}
