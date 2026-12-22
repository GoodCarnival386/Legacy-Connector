package org.kylepitcock.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.storage.LevelData;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.LegacyLevelType1152;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.Misc1152;

/** 1.15's {@code OverworldBiomeSourceSettings} (MCP {@code OverworldBiomeProviderSettings}): the world's seed and type. */
public class LegacyOverworldSourceSettings1152 implements LegacyBiomeSourceSettings1152 {
    private final long seed;
    private final LegacyLevelType1152 generatorType;
    private LegacyOverworldSettings1152 generatorSettings = new LegacyOverworldSettings1152();

    public LegacyOverworldSourceSettings1152(LevelData level) {
        this.seed = Misc1152.worldSeed(level);
        this.generatorType = LegacyLevelType1152.of(level);
    }

    public LegacyOverworldSourceSettings1152 setGeneratorSettings(LegacyOverworldSettings1152 settings) {
        this.generatorSettings = settings;
        return this;
    }

    public long getSeed() {
        return seed;
    }

    public LegacyLevelType1152 getGeneratorType() {
        return generatorType;
    }

    public LegacyOverworldSettings1152 getGeneratorSettings() {
        return generatorSettings;
    }
}
