package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;

/** 1.17's {@code RangeDecoratorConfiguration}: a height provider (1.18's height range placement). */
public class RangeDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public final HeightProvider height;

    public RangeDecoratorConfiguration1171(HeightProvider height) {
        this.height = height;
    }
}
