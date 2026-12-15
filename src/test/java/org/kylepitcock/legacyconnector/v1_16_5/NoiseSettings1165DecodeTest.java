package org.kylepitcock.legacyconnector.v1_16_5;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.resource.DataConverter1201;

/** A 1.16 noise_settings file, approximated by the loader's data converter, decodes as a 1.21.1 {@code NoiseGeneratorSettings}. */
class NoiseSettings1165DecodeTest {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final String VOID_ISLANDS = """
            {"bedrock_roof_position":-10,"bedrock_floor_position":-10,"sea_level":0,"disable_mob_generation":true,
             "structures":{"structures":{"minecraft:igloo":{"spacing":32,"separation":8,"salt":14357618}}},
             "noise":{"island_noise_override":true,"density_factor":0.0,"density_offset":0.0,"simplex_surface_noise":true,
              "bottom_slide":{"target":-30,"size":7,"offset":1},"size_horizontal":2,"size_vertical":1,"height":128,
              "sampling":{"xz_scale":2.0,"y_scale":1.0,"xz_factor":80.0,"y_factor":160.0},"top_slide":{"target":-3000,"size":64,"offset":-46}},
             "default_block":{"Name":"minecraft:air"},"default_fluid":{"Name":"minecraft:air"}}""";

    private static final String OVERWORLD_LIKE = """
            {"bedrock_roof_position":-10,"bedrock_floor_position":0,"sea_level":63,"disable_mob_generation":false,
             "noise":{"density_factor":1.0,"density_offset":-0.46875,"bottom_slide":{"target":-30,"size":0,"offset":0},
              "size_horizontal":1,"size_vertical":2,"height":256,"sampling":{"xz_scale":0.9999999814507745,"y_scale":0.9999999814507745,
              "xz_factor":80.0,"y_factor":160.0},"top_slide":{"target":-10,"size":3,"offset":0},"random_density_offset":true},
             "default_block":{"Name":"minecraft:stone"},"default_fluid":{"Name":"minecraft:water","Properties":{"level":"0"}}}""";

    private static NoiseGeneratorSettings decode(String json) {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        List<DataConverter1201.Out> outs = DataConverter1201.convert("data/m/worldgen/noise_settings/n.json", json.getBytes(StandardCharsets.UTF_8), stats);
        assertEquals(1, outs.size());
        assertEquals(1, stats.counts.getOrDefault("noise_settings_approximated", 0), stats.toString());
        JsonElement converted = JsonParser.parseString(new String(outs.get(0).data(), StandardCharsets.UTF_8));
        return NoiseGeneratorSettings.DIRECT_CODEC.parse(JsonOps.INSTANCE, converted).getOrThrow(m -> new AssertionError(m + "\n" + converted));
    }

    @Test
    void floatingIslandsOfAirDecode() {
        NoiseGeneratorSettings s = decode(VOID_ISLANDS);
        assertEquals(0, s.seaLevel());
        assertTrue(s.disableMobGeneration());
        assertEquals(128, s.noiseSettings().height());
        assertTrue(s.defaultBlock().isAir());
    }

    @Test
    void overworldLikeSettingsDecodeWithTheirShape() {
        NoiseGeneratorSettings s = decode(OVERWORLD_LIKE);
        assertEquals(63, s.seaLevel());
        assertEquals(0, s.noiseSettings().minY());
        assertEquals(256, s.noiseSettings().height());
        assertEquals(Blocks.STONE, s.defaultBlock().getBlock());
        assertFalse(s.aquifersEnabled());
        assertTrue(s.useLegacyRandomSource());
    }
}
