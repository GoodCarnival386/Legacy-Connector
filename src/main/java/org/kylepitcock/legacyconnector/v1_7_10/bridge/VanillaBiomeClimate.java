package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import com.mojang.serialization.MapCodec;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * 1.7.10 mods change the climate of a vanilla biome by writing its fields ({@code BiomeGenBase.birchForest.temperature = 0F}, then
 * {@code setEnableSnow()}): snow falls there, and grass and leaves take the cold colours, since the colour maps read the temperature. The game's
 * biome those legacy biomes generate as gets the changed climate through a biome modifier of the layer (the native extension point; biomes no
 * legacy mod changed, and every modded biome, are left as they are). Where several legacy biomes generate as one modern biome (Birch Forest and
 * Birch Forest Hills), the lowest legacy id a mod changed decides.
 */
public record VanillaBiomeClimate() implements BiomeModifier {
    public static final MapCodec<VanillaBiomeClimate> CODEC = MapCodec.unit(VanillaBiomeClimate::new);
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> REGISTER =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, "legacyconnector");

    static {
        REGISTER.register("vanilla_climate", () -> CODEC);
    }

    private static final Set<ResourceLocation> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.MODIFY) return;
        var key = biome.unwrapKey();
        if (key.isEmpty() || !"minecraft".equals(key.get().location().getNamespace())) return;
        BiomeGenBase changed = changedLegacyBiome(key.get().location());
        if (changed == null) return;
        var climate = builder.getClimateSettings();
        float was = climate.getTemperature();
        climate.setTemperature(changed.temperature);
        climate.setDownfall(changed.rainfall);
        if (changed.getEnableSnow()) climate.setHasPrecipitation(true);
        if (LOGGED.add(key.get().location())) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Biomes").info("A legacy mod changed the climate of biome {} ({}): {} gets temperature {} (was {}), rainfall {}{}",
                    changed.biomeID, changed.biomeName, key.get().location(), changed.temperature, was, changed.rainfall, changed.getEnableSnow() ? ", snow" : "");
        }
    }

    /** The legacy game biome generating as {@code modern} whose climate a mod changed (the lowest id), or null. */
    static BiomeGenBase changedLegacyBiome(ResourceLocation modern) {
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        for (int id = 0; id < list.length; id++) {
            BiomeGenBase b = list[id];
            if (b == null || !LegacyEntitySpawns.isVanillaBiomeId(id) || b.mcc$isModBiome() || !b.mcc$climateChanged()) continue;
            if (modern.equals(LegacyEntitySpawns.modernBiome(b))) return b;
        }
        return null;
    }

    /** One instance of the modifier in the generated data pack (it changes nothing where no legacy mod changed a biome). */
    public static void contribute(Map<String, Supplier<byte[]>> out) {
        byte[] json = "{\"type\":\"legacyconnector:vanilla_climate\"}".getBytes(StandardCharsets.UTF_8);
        out.put("data/legacyconnector/neoforge/biome_modifier/vanilla_climate.json", () -> json);
    }
}
