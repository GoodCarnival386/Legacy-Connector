package org.kylebeep.legacyconnector.v1_15_2.migrate;

import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/** Minecraft 1.15's {@code FrequencyDecoratorConfiguration} (MCP {@code FrequencyConfig}; 1.16: a count): how many times a decorator places. */
public class LegacyFrequency1152 implements DecoratorConfiguration1171 {
    public final int count;

    /** 1.16.1's codec of the configuration, which a mod's decorator names as its own. */
    public static final com.mojang.serialization.Codec<LegacyFrequency1152> CODEC =
            com.mojang.serialization.Codec.INT.fieldOf("count").<LegacyFrequency1152>xmap(LegacyFrequency1152::new, c -> c.count).codec();

    public LegacyFrequency1152(int count) {
        this.count = count;
    }
}
