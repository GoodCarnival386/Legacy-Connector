package org.kylebeep.legacyconnector.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.LoggerFactory;

/**
 * Whether a column is drawn with rain or with snow. Up to 1.12.2 the renderer passed the biome's temperature and the height the rain falls to through the
 * world's chunk manager ({@code getTemperatureAtHeight}), and a mod's own manager may answer by its own climate and season. Asked only once a mod made
 * such a manager, or replaced the world's rule for snow ({@code WorldRules1710}).
 */
public final class RainOrSnow {
    private static volatile boolean failed;

    private RainOrSnow() {}

    public static Biome.Precipitation of(Biome biome, BlockPos pos, Biome.Precipitation vanilla) {
        if (vanilla != Biome.Precipitation.NONE && Minecraft.getInstance().level != null) {
            Boolean snow = org.kylebeep.legacyconnector.v1_7_10.bridge.WorldRules1710.fallsAsSnow(Minecraft.getInstance().level, pos);
            if (snow != null) return snow ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
        }
        boolean older = legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager.mcc$ownTemperature;
        boolean later = legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider.mcc$ownTemperature;
        if (!older && !later || failed || vanilla == Biome.Precipitation.NONE) return vanilla;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return vanilla;
        try {
            int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
            if (older) {
                var manager = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level).getWorldChunkManager();
                if (manager != null && manager.mcc$hasOwnTemperature()) return at(manager.getTemperatureAtHeight(biome.getTemperature(pos), height));
            }
            if (later) {
                var provider = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(level).getBiomeProvider();
                if (provider != null && provider.mcc$hasOwnTemperature()) return at(provider.getTemperatureAtHeight(biome.getTemperature(pos), height));
            }
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            LoggerFactory.getLogger("LegacyConnector").warn("getTemperatureAtHeight of a chunk manager failed; rain and snow follow the biomes", e);
        }
        return vanilla;
    }

    /** The old renderers' limit. */
    static Biome.Precipitation at(float temperature) {
        return temperature >= 0.15F ? Biome.Precipitation.RAIN : Biome.Precipitation.SNOW;
    }
}
