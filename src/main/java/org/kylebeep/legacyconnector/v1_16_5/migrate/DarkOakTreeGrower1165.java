package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** 1.16's {@code DarkOakTree} (Mojang: {@code DarkOakTreeGrower}, gone in 1.20.3): the game's {@code TreeGrower.DARK_OAK} ({@link VanillaMegaTreeGrower1165}). */
public class DarkOakTreeGrower1165 extends VanillaMegaTreeGrower1165 {
    public DarkOakTreeGrower1165() {
        super(TreeGrower.DARK_OAK);
    }

    // declared here for mixins that target this class
    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return super.getConfiguredFeature(random, hasFlowers);
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredMegaFeature(RandomSource random) {
        return super.getConfiguredMegaFeature(random);
    }
}
