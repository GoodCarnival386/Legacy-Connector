package org.kylepitcock.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.storage.LevelData;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.Misc1152;

/** 1.15's {@code TheEndBiomeSourceSettings} (MCP {@code EndBiomeProviderSettings}). */
public class LegacyEndSourceSettings1152 implements LegacyBiomeSourceSettings1152 {
    private final long seed;

    public LegacyEndSourceSettings1152(LevelData level) {
        this.seed = Misc1152.worldSeed(level);
    }

    public long getSeed() {
        return seed;
    }
}
