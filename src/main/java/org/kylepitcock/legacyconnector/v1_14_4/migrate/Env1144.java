package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;

/**
 * 1.14's {@code IEnviromentBlockReader} (Mojang {@code BlockAndBiomeGetter}): the view block colour handlers and block rendering get, with the biome and a packed
 * light value. 1.15 made it {@code ILightReader} ({@code BlockAndTintGetter}), which asks for a tint instead of the biome. The class is renamed onto
 * {@code BlockAndTintGetter} (forward/1.14.4/mc-classes.tsv), so a mod's colour handler implements the modern interface; the two methods 1.15 took away come here.
 */
public final class Env1144 {
    private Env1144() {}

    /** {@code getBiome(pos)}: from the level behind the view; a chunk-cache view (block rendering) has none, there the client level answers. */
    public static Biome getBiome(BlockAndTintGetter view, BlockPos pos) {
        if (view instanceof LevelReader level) return level.getBiome(pos).value();
        LevelReader level = clientLevel();
        if (level != null) return level.getBiome(pos).value();
        throw new IllegalStateException("no level to read the biome at " + pos + " from " + view.getClass().getName());
    }

    /** {@code getLightColor(pos, minBlockLight)}: sky light in the high 16 bits, block light (at least the given value) in the low, each times 16. */
    public static int getLightColor(BlockAndTintGetter view, BlockPos pos, int minBlockLight) {
        int sky = view.getBrightness(LightLayer.SKY, pos);
        int block = Math.max(view.getBrightness(LightLayer.BLOCK, pos), minBlockLight);
        return sky << 20 | block << 4;
    }

    private static LevelReader clientLevel() {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) return Client.level();
        return null;
    }

    private static final class Client {
        static LevelReader level() {
            return net.minecraft.client.Minecraft.getInstance().level;
        }
    }
}
